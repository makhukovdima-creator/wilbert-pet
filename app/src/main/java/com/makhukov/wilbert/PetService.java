package com.makhukov.wilbert;

import android.app.AppOpsManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PetService extends Service implements PetView.Listener {

    public static final String ACTION_START = "com.makhukov.wilbert.action.START";
    public static final String ACTION_STOP = "com.makhukov.wilbert.action.STOP";
    public static final String ACTION_RELOAD = "com.makhukov.wilbert.action.RELOAD";
    public static final String ACTION_MENU = "com.makhukov.wilbert.action.MENU";
    public static final String ACTION_FEED = "com.makhukov.wilbert.action.FEED";
    public static final String ACTION_PLAY = "com.makhukov.wilbert.action.PLAY";
    public static final String ACTION_SLEEP = "com.makhukov.wilbert.action.SLEEP";

    private static final int NOTIF_ID = 1001;
    private static final String CHANNEL = "wilbert_pet";

    private static final String[] MUSIC_PKGS = {
            "com.spotify.music", "com.google.android.apps.youtube.music",
            "com.yandex.music", "ru.yandex.music",
            "com.apple.android.music", "com.amazon.mp3"
    };
    private static final String[] MORNING = {
            "доброе утро", "просыпайся", "утро, кофе?"
    };
    private static final String[] EVENING = {
            "поздно уже", "скоро спать", "не засиживайся"
    };
    private static final String[] W_SUNNY = {
            "солнце за окном", "хорошая погода, гулять бы"
    };
    private static final String[] W_CLOUDY = {
            "пасмурно, но жить можно", "серо за окном"
    };
    private static final String[] W_RAIN = {
            "дождь, зонт не забудь", "кажется, дождь"
    };
    private static final String[] W_SNOW = {
            "снег! красиво", "снег, одевайся теплее"
    };
    private static final String[] W_STORM = {
            "гроза, я дома"
    };

    private String[] TAP;
    private String[] PETTED;
    private String[] FEED;
    private String[] WAKE;
    private String[] SLEEP;
    private String[] CHARGE;
    private String[] UNPLUG;
    private String[] ANGRY;
    private String[] LOW_BATTERY;
    private String[] MICRO;
    private String[] GESTURE;
    private int persona;
    private int outfit;
    private int holiday;
    private int holidayMode;
    private long lastAutoPersonaAt;
    private int stage = 1;
    private boolean focusOn;
    private long focusUntil;
    private static final String[] FOOD_NAMES = {"рыбка", "морковка", "печенье"};
    private static final String[] FOOD_FISH = {
            "рыбка! моя любимая", "ням, рыбка", "ещё рыбки!"
    };
    private static final String[] FOOD_CARROT = {
            "морковка, хруст", "ням, морковка", "полезно и вкусно"
    };
    private static final String[] FOOD_COOKIE = {
            "печенье! сладкое", "ням, печенье", "ещё печенюшку"
    };
    private static final String[] MEME = {
            "я не ленивый, я в энергосберегающем режиме",
            "мой план на день: дышать и висеть",
            "если что, я не кот, я гну",
            "у меня лапки, я ни при чём",
            "не баг, а фича",
            "я в отпуске, я на экране",
            "жизнь — это баг, я в нём живу",
            "работа не волк, а я гну",
            "дай пять, только аккуратно",
            "я не толстый, я уютный",
            "внимание, я делаю важный вид",
            "я бы поел, но сначала погладь",
            "не трогай, у меня медитация",
            "мой IQ — 1024, как разрешение",
            "а где моя рыбка?",
            "у тебя есть планы? у меня нет",
            "я не сплю, я моргаю медленно",
            "кто я? голова с кистью",
            "может, хватит работать? я не настаиваю",
            "я тут главный по уюту",
            "у меня нет кнопки выключения, только ты",
            "сегодня я особенно круглый",
            "погладь меня, я обновляюсь",
            "ты не поверишь, но я снова голоден",
            "мой хвост? я его не нашёл",
            "я в форме, просто форма круглая",
            "не смотри так, я стесняюсь",
            "я не игнорирую, я задумался",
            "всё под контролем, наверное",
            "улыбнись, я же вижу",
            "я бы помог, но у меня только морда",
            "в этом экране тесно, но уютно",
            "слышал, ты опять в телефоне",
            "я не завишу от тебя... но подойди",
            "сегодня отличный день, чтобы ничего не делать",
            "запиши: я молодец",
            "я тут за главного по позитиву",
            "не грусти, у тебя есть я",
            "а можно я просто буду рядом?",
            "я тебя не отвлекаю? я просто смотрю"
    };
    private static final String[] TRUST_HIGH = {
            "я тебе доверяю", "с тобой спокойно", "ты правда мой",
            "я заметил, ты часто рядом", "мне хорошо с тобой",
            "я привык к тебе", "ты не такой, как все",
            "с тобой можно молчать", "я тебя запомнил"
    };
    private static final String[] TRUST_TOP = {
            "ты мой человек", "я без тебя не завишу, но скучаю",
            "если что, я всегда тут", "ты самый близкий",
            "я тебе верю больше, чем экрану", "один такой, и это ты"
    };
    public static final String[] STAGE_NAMES = {"малыш", "шалопай", "взрослый", "мудрец", "легенда"};
    private static final String[] DREAMS = {
            "мне снилась рыбка", "снилось, что я летал", "снилась огромная морковка",
            "снилось, что я нарисован", "снились горы и ветер", "снилось, что ты меня гладил"
    };
    private static final String[] NOTES = {
            "записка: ты классный", "записка: не забудь поесть", "записка: я тебя ценю",
            "записка: улыбнись", "записка: сегодня ты молодец"
    };
    private static final String[] TRUST_ASCEND = {
            "", "мы только знакомимся", "кажется, я тебе нравлюсь",
            "теперь ты мой друг", "я тебя близко подпускаю", "ты стал мне родным"
    };
    private static final String[] WATER = {
            "попей воды", "водички бы", "не забудь про воду"
    };

    private WindowManager wm;
    private PetView pet;
    private TextView bubble;
    private CarrotBubbleView carrot;
    private WindowManager.LayoutParams petLp;
    private WindowManager.LayoutParams bubbleLp;
    private WindowManager.LayoutParams carrotLp;
    private boolean bubbleOn;
    private boolean carrotOn;
    private boolean dragging;
    private Bitmap[] frames;

    private PetPrefs prefs;
    private final Handler h = new Handler(Looper.getMainLooper());

    private int screenW;
    private int screenH;
    private int sizePx;
    private float grabX;
    private float grabY;

    private float hunger;
    private boolean hungry;
    private boolean asleep;
    private boolean autoSleep;
    private boolean charging;
    private boolean batterySeen;
    private boolean lowWarned;
    private int batteryPercent = -1;
    private boolean petting;

    private long lastInteraction;
    private long lastAppCheck;
    private String lastAppPkg = "";
    private long lastReactAt;
    private int tapSeq;
    private long tapWindowStart;
    private long lastNotifAt;
    private long lastMusicAt;
    private String lastTrack = "";
    private LinearLayout menu;
    private WindowManager.LayoutParams menuLp;
    private boolean menuOn;
    private boolean hidden;
    private boolean flinging;
    private float flingVx;
    private float flingVy;
    private long flingLast;
    private boolean wandering;
    private float wanderFromX;
    private float wanderFromY;
    private float wanderToX;
    private float wanderToY;
    private long wanderStart;
    private ExecutorService weatherExec;
    private boolean weatherFetching;
    private TextView fish;
    private WindowManager.LayoutParams fishLp;
    private boolean fishOn;
    private int fishScore;
    private int dayX = -1;
    private int dayY = -1;
    private boolean flying;
    private TextView flyView;

    private static WeakReference<PetService> current;

    private BroadcastReceiver batteryRx;
    private final java.util.Map<String, String[]> appPhrases = new java.util.HashMap<>();
    private final java.util.Map<String, String[]> notifPhrases = new java.util.HashMap<>();

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new PetPrefs(this);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        frames = loadFrames();
        createChannel();
        loadPersona();
        outfit = prefs.outfit();
        holidayMode = prefs.holidayMode();
        holiday = effectiveHoliday();
        stage = prefs.stage();
        lastInteraction = System.currentTimeMillis();
        buildAppPhrases();
        buildNotifPhrases();
        current = new WeakReference<>(this);
        weatherExec = Executors.newSingleThreadExecutor();
        Calendar dayCal = Calendar.getInstance();
        prefs.resetTasksIfNewDay(dayCal.get(Calendar.YEAR) * 1000 + dayCal.get(Calendar.DAY_OF_YEAR));
        checkNewDay();
        WilbertWidget.update(this);

        batteryRx = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                onBattery(intent);
            }
        };
        IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(batteryRx, f, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(batteryRx, f);
        }
    }

    private void loadPersona() {
        persona = prefs.persona();
        TAP = Phrases.get(persona, Phrases.TAP);
        PETTED = Phrases.get(persona, Phrases.PETTED);
        FEED = Phrases.get(persona, Phrases.FEED);
        WAKE = Phrases.get(persona, Phrases.WAKE);
        SLEEP = Phrases.get(persona, Phrases.SLEEP);
        CHARGE = Phrases.get(persona, Phrases.CHARGE);
        UNPLUG = Phrases.get(persona, Phrases.UNPLUG);
        ANGRY = Phrases.get(persona, Phrases.ANGRY);
        LOW_BATTERY = Phrases.get(persona, Phrases.LOW_BATTERY);
        MICRO = Phrases.get(persona, Phrases.MICRO);
        GESTURE = Phrases.get(persona, Phrases.GESTURE);
    }

    private void cyclePersona() {
        persona = (persona + 1) % Phrases.count();
        prefs.setPersona(persona);
        loadPersona();
        Calendar c = Calendar.getInstance();
        int day = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
        prefs.setManualPersonaDay(day);
        prefs.setAutoPersonaDay(day);
        say("теперь я " + Phrases.name(persona));
    }

    private int today() {
        Calendar c = Calendar.getInstance();
        return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
    }

    private void maybeAutoPersona() {
        long now = System.currentTimeMillis();
        if (now - lastAutoPersonaAt < 4 * 3600 * 1000L) return;
        lastAutoPersonaAt = now;
        int pets = prefs.pets();
        int taps = prefs.taps();
        int days = prefs.daysTogether();
        int m = pets * 2;
        int d = taps / 5;
        int f = days * 3;
        int target = 0;
        if (m >= 5 && m >= d && m >= f) {
            target = 1;
        } else if (d >= 10 && d > m && d >= f) {
            target = 2;
        } else if (f >= 6 && f > m && f > d) {
            target = 3;
        }
        if (target != persona) {
            persona = target;
            prefs.setPersona(target);
            loadPersona();
            say("кажется, я стал " + Phrases.name(target));
        }
    }

    private int holidayToday() {
        Calendar c = Calendar.getInstance();
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);
        if ((month == Calendar.DECEMBER && day >= 20) || (month == Calendar.JANUARY && day <= 10)) {
            return 1;
        }
        if ((month == Calendar.OCTOBER && day >= 25) || (month == Calendar.NOVEMBER && day <= 1)) {
            return 2;
        }
        return 0;
    }

    private int effectiveHoliday() {
        if (holidayMode == 1) return 0;
        if (holidayMode == 2) return 1;
        if (holidayMode == 3) return 2;
        return holidayToday();
    }

    private void cycleOutfit() {
        outfit = (outfit + 1) % 5;
        prefs.setOutfit(outfit);
        if (pet != null) pet.setOutfit(outfit);
        say(pick(new String[]{"как тебе мой новый вид?", "мне идёт?", "обновка!"}));
    }

    private Bitmap[] loadFrames() {
        Bitmap[] f = new Bitmap[8];
        f[PetView.EMO_REST] = loadAsset("wilbert_rest.png");
        f[PetView.EMO_CALM] = loadAsset("wilbert_calm.png");
        f[PetView.EMO_HAPPY] = loadAsset("wilbert_happy.png");
        f[PetView.EMO_SAD] = loadAsset("wilbert_sad.png");
        f[PetView.EMO_ANGRY] = loadAsset("wilbert_angry.png");
        f[PetView.EMO_SMIRK] = loadAsset("wilbert_smirk.png");
        f[PetView.EMO_SLEEP] = loadAsset("wilbert_sleep.png");
        f[PetView.EMO_LOVE] = loadAsset("wilbert_love.png");
        return f;
    }

    private Bitmap loadAsset(String name) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inScaled = false;
            Bitmap b = BitmapFactory.decodeStream(getAssets().open(name), null, o);
            if (b != null) {
                b.setDensity(Bitmap.DENSITY_NONE);
            }
            return b;
        } catch (Exception e) {
            return null;
        }
    }

    private void createChannel() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Wilbert",
                NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Питомец поверх экрана");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
    }

    private void buildAppPhrases() {
        appPhrases.put("com.google.android.youtube",
                new String[]{"ооо, ютуб. давай смотреть", "видео? я за", "листай дальше, интересно"});
        appPhrases.put("org.telegram.messenger",
                new String[]{"кому пишешь?", "передай привет", "опять телега"});
        appPhrases.put("com.android.chrome",
                new String[]{"что гуглим?", "нашёл что искал?", "интернет, понятно"});
        appPhrases.put("com.instagram.android",
                new String[]{"лента?", "показывай, что там", "лайкай уже"});
        appPhrases.put("com.zhiliaoapp.musically",
                new String[]{"тикток? я с тобой", "ещё один ролик, да"});
        appPhrases.put("com.ss.android.ugc.trill",
                new String[]{"тикток? я с тобой", "ещё один ролик, да"});
        appPhrases.put("com.vkontakte.android",
                new String[]{"вк, залипаем", "кто там пишет?"});
        appPhrases.put("com.google.android.apps.photos",
                new String[]{"фоточки!", "а меня туда добавишь?"});
        appPhrases.put("com.google.android.apps.maps",
                new String[]{"куда едем?", "я за штурмана"});
        appPhrases.put("com.spotify.music",
                new String[]{"музыку? погромче", "потанцуем"});
        appPhrases.put("com.google.android.gm",
                new String[]{"письма, скука", "ответь уже"});
        appPhrases.put("com.android.camera",
                new String[]{"меня сфоткай!", "я готов позировать"});
    }

    private void buildNotifPhrases() {
        notifPhrases.put("org.telegram.messenger",
                new String[]{"тебе сообщение", "кто там пишет?", "телега зовёт"});
        notifPhrases.put("com.whatsapp",
                new String[]{"тебе в ватсап", "кто-то пишет"});
        notifPhrases.put("com.viber.voip",
                new String[]{"вайбер, тебе"});
        notifPhrases.put("com.vkontakte.android",
                new String[]{"в вк движ"});
        notifPhrases.put("com.google.android.gm",
                new String[]{"письмо пришло", "почта, глянь"});
        notifPhrases.put("com.discord",
                new String[]{"дискорд зовёт"});
        notifPhrases.put("com.instagram.android",
                new String[]{"инста, тебе"});
    }

    public static void onSystemNotification(StatusBarNotification sbn) {
        PetService s = current == null ? null : current.get();
        if (s != null) s.handleNotification(sbn);
    }

    private boolean isMusicPkg(String pkg) {
        for (String p : MUSIC_PKGS) {
            if (p.equals(pkg)) return true;
        }
        return false;
    }

    private void handleNotification(StatusBarNotification sbn) {
        if (sbn == null || hidden) return;
        String pkg = sbn.getPackageName();
        if (pkg == null || pkg.equals(getPackageName())) return;
        if (asleep) return;
        Notification n = sbn.getNotification();
        if (n == null) return;
        long now = System.currentTimeMillis();
        Bundle ex = n.extras;

        boolean music = Notification.CATEGORY_TRANSPORT.equals(n.category) || isMusicPkg(pkg);
        if (music) {
            if (now - lastMusicAt < 45000) return;
            CharSequence title = ex == null ? null : ex.getCharSequence(Notification.EXTRA_TITLE);
            String t = title == null ? "" : title.toString().trim();
            if (t.isEmpty() || t.equals(lastTrack)) return;
            lastTrack = t;
            lastMusicAt = now;
            if (pet != null) pet.startDance();
            say(pick(new String[]{
                    "о, " + t + "? хороший выбор",
                    "ставим " + t + " погромче?",
                    "музыка: " + t + ". я за"
            }));
            return;
        }

        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0 || sbn.isOngoing()) return;
        String[] phrases = notifPhrases.get(pkg);
        if (phrases == null) return;
        if (now - lastNotifAt < 30000) return;
        lastNotifAt = now;
        say(pick(phrases));
    }

    private void addProgress(int exp) {
        int before = prefs.level();
        prefs.addExp(exp);
        int after = prefs.level();
        if (after > before) {
            say("уровень " + after + "!");
        }
        checkAchievements();
        checkEvolution();
        checkTrust();
    }

    private void checkEvolution() {
        int ns = prefs.stage();
        if (ns > stage) {
            stage = ns;
            if (pet != null) {
                pet.setStage(ns);
                pet.playHappy();
            }
            say("я вырос! теперь я " + STAGE_NAMES[Math.min(STAGE_NAMES.length - 1, ns - 1)]);
            flyEmoji("✨");
            WilbertWidget.update(this);
        }
    }

    private void checkTrust() {
        int tl = prefs.trustLevel();
        if (tl > prefs.lastTrustLevel()) {
            prefs.setLastTrustLevel(tl);
            say(TRUST_ASCEND[Math.min(TRUST_ASCEND.length - 1, tl)]);
        }
    }

    private void checkAchievements() {
        if (prefs.pets() >= 1 && prefs.unlock("first_pet")) {
            say("достижение: первое поглаживание");
        }
        if (prefs.pets() >= 10 && prefs.unlock("pet_10")) {
            say("достижение: 10 поглаживаний");
        }
        if (prefs.pets() >= 50 && prefs.unlock("pet_50")) {
            say("достижение: 50 поглаживаний");
        }
        if (prefs.feeds() >= 10 && prefs.unlock("feed_10")) {
            say("достижение: 10 кормлений");
        }
        if (prefs.taps() >= 100 && prefs.unlock("tap_100")) {
            say("достижение: 100 тапов");
        }
        if (prefs.charges() >= 5 && prefs.unlock("charge_5")) {
            say("достижение: 5 зарядок");
        }
        if (prefs.daysTogether() >= 3 && prefs.unlock("days_3")) {
            say("достижение: 3 дня вместе");
        }
        if (prefs.level() >= 5 && prefs.unlock("level_5")) {
            say("достижение: 5 уровень");
        }
    }

    private void checkNewDay() {
        prefs.ensureFirstRun(System.currentTimeMillis());
        Calendar c = Calendar.getInstance();
        int day = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
        prefs.resetTasksIfNewDay(day);
        if (prefs.lastDay() != day) {
            prefs.setLastDay(day);
            addProgress(5);
        }
        WilbertWidget.update(this);
    }

    private void feed() {
        feedWith(prefs.favoriteFood());
    }

    private void feedWith(int food) {
        lastInteraction = System.currentTimeMillis();
        hunger = 0f;
        hungry = false;
        prefs.setHunger(0f);
        prefs.setLastUpdate(lastInteraction);
        prefs.logDiary("feeds");
        updatePet();
        if (pet != null) pet.playHappy();
        prefs.addFeed();
        prefs.addTaskFeed();
        String[] words = food == 0 ? FOOD_FISH : (food == 1 ? FOOD_CARROT : FOOD_COOKIE);
        addProgress(food == prefs.favoriteFood() ? 6 : 4);
        checkTasks();
        say(pick(words));
    }

    private void checkTasks() {
        Calendar c = Calendar.getInstance();
        prefs.resetTasksIfNewDay(c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR));
        if (prefs.tasksDone() && !prefs.taskRewarded()) {
            prefs.setTaskRewarded(true);
            addProgress(10);
            say("все задания на сегодня!");
        }
        WilbertWidget.update(this);
    }

    private void checkTimeGreetings() {
        Calendar c = Calendar.getInstance();
        int hour = c.get(Calendar.HOUR_OF_DAY);
        int day = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
        if (hour >= 7 && hour < 11 && prefs.lastMorningDay() != day) {
            prefs.setLastMorningDay(day);
            if (!asleep) say(pick(MORNING));
        }
        if (hour >= 22 && hour < 24 && prefs.lastEveningDay() != day) {
            prefs.setLastEveningDay(day);
            if (!asleep) say(pick(EVENING));
        }
    }

    private void fetchWeather() {
        if (weatherFetching || weatherExec == null) return;
        weatherFetching = true;
        weatherExec.execute(new Runnable() {
            @Override
            public void run() {
                double lat = 55.75;
                double lon = 37.62;
                String ipBody = httpGet("https://ipapi.co/json/");
                if (ipBody != null) {
                    try {
                        org.json.JSONObject o = new org.json.JSONObject(ipBody);
                        lat = o.optDouble("latitude", lat);
                        lon = o.optDouble("longitude", lon);
                    } catch (Exception ignored) {
                    }
                }
                final double flat = lat;
                final double flon = lon;
                String w = httpGet("https://api.open-meteo.com/v1/forecast?latitude=" + flat
                        + "&longitude=" + flon
                        + "&current=temperature_2m,weather_code&timezone=auto");
                int code = -1;
                double temp = 0;
                if (w != null) {
                    try {
                        org.json.JSONObject o = new org.json.JSONObject(w);
                        org.json.JSONObject cur = o.getJSONObject("current");
                        code = cur.optInt("weather_code", -1);
                        temp = cur.optDouble("temperature_2m", 0);
                    } catch (Exception ignored) {
                    }
                }
                final int fcode = code;
                final double ftemp = temp;
                h.post(new Runnable() {
                    @Override
                    public void run() {
                        applyWeather(fcode, ftemp);
                    }
                });
            }
        });
    }

    private void applyWeather(int code, double temp) {
        weatherFetching = false;
        long now = System.currentTimeMillis();
        if (code < 0) {
            prefs.setLastWeatherAt(now - 2 * 3600 * 1000L);
            return;
        }
        prefs.setLastWeatherAt(now);
        String cat;
        String[] phrases;
        if (code == 0) {
            cat = "sun";
            phrases = W_SUNNY;
        } else if (code <= 3 || code == 45 || code == 48) {
            cat = "cloud";
            phrases = W_CLOUDY;
        } else if (code >= 71 && code <= 77) {
            cat = "snow";
            phrases = W_SNOW;
        } else if (code >= 95) {
            cat = "storm";
            phrases = W_STORM;
        } else {
            cat = "rain";
            phrases = W_RAIN;
        }
        if (!cat.equals(prefs.lastWeatherCat())) {
            prefs.setLastWeatherCat(cat);
            if (!asleep) say(pick(phrases));
        }
        if (!asleep && temp > 28) {
            say("жара, водички");
        } else if (!asleep && temp < -5) {
            say("холодно, шапку");
        }
    }

    private String httpGet(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL u = new URL(urlStr);
            conn = (HttpURLConnection) u.openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestProperty("User-Agent", "WilbertPet");
            InputStream is = conn.getInputStream();
            BufferedReader r = new BufferedReader(new InputStreamReader(is, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) {
                sb.append(line);
            }
            r.close();
            return sb.toString();
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private void buildMenu() {
        menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFF4F7FB);
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), 0xFFD6DFEC);
        menu.setBackground(bg);
        menu.setPadding(dp(6), dp(6), dp(6), dp(6));

        addMenuItem("Рыбка", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                feedWith(0);
            }
        });
        addMenuItem("Морковка", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                feedWith(1);
            }
        });
        addMenuItem("Печенье", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                feedWith(2);
            }
        });
        addMenuItem("Играть", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                startGame();
            }
        });
        addMenuItem("Фокус 25 мин", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                startFocus();
            }
        });
        addMenuItem(asleep ? "Разбудить" : "Спать", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                if (asleep) {
                    setSleep(false, false);
                    say(pick(WAKE));
                } else {
                    setSleep(true, false);
                    say(pick(SLEEP));
                }
            }
        });
        addMenuItem("Одежда", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                cycleOutfit();
            }
        });
        addMenuItem("Скрыть на час", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideForHour();
            }
        });
        addMenuItem("Настройки", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                hideMenu.run();
                Intent i = new Intent(PetService.this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    startActivity(i);
                } catch (Exception ignored) {
                }
            }
        });

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        menuLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        menuLp.gravity = Gravity.TOP | Gravity.START;
    }

    private void addMenuItem(String label, View.OnClickListener click) {
        TextView item = new TextView(this);
        item.setText(label);
        item.setTextSize(14f);
        item.setTextColor(0xFF101725);
        item.setPadding(dp(16), dp(10), dp(16), dp(10));
        item.setClickable(true);
        item.setOnClickListener(click);
        menu.addView(item, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void showMenu() {
        if (petLp == null || hidden) return;
        hideMenu.run();
        buildMenu();
        menu.measure(View.MeasureSpec.makeMeasureSpec(screenW - dp(16), View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int bw = menu.getMeasuredWidth();
        int bh = menu.getMeasuredHeight();
        menuLp.x = clamp(petLp.x + sizePx / 2 - bw / 2, dp(4), Math.max(dp(4), screenW - bw - dp(4)));
        menuLp.y = Math.max(dp(4), petLp.y - bh - dp(6));
        try {
            wm.addView(menu, menuLp);
            menuOn = true;
        } catch (Exception ignored) {
            return;
        }
        h.removeCallbacks(hideMenu);
        h.postDelayed(hideMenu, 7000);
    }

    private final Runnable hideMenu = new Runnable() {
        @Override
        public void run() {
            if (menuOn && menu != null) {
                try {
                    wm.removeView(menu);
                } catch (Exception ignored) {
                }
                menuOn = false;
            }
        }
    };

    private void hideForHour() {
        hideMenu.run();
        hidden = true;
        if (pet != null) {
            try {
                wm.removeView(pet);
            } catch (Exception ignored) {
            }
            pet = null;
        }
        if (bubbleOn) {
            try {
                wm.removeView(bubble);
            } catch (Exception ignored) {
            }
            bubbleOn = false;
        }
        if (carrotOn) {
            try {
                wm.removeView(carrot);
            } catch (Exception ignored) {
            }
            carrotOn = false;
        }
        toast("Wilbert спрятался на час");
        h.postDelayed(restoreWilbert, 3600000);
    }

    private void startGame() {
        if (fishOn || pet == null || screenW <= 0) return;
        fishOn = true;
        fishScore = 0;
        pet.playHappy();
        if (fish == null) {
            fish = new TextView(this);
            fish.setText("🐟");
            fish.setTextSize(30f);
            fish.setGravity(Gravity.CENTER);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFFEAF7FF);
            bg.setCornerRadius(dp(20));
            bg.setStroke(dp(1), 0xFFB9D4EE);
            fish.setBackground(bg);
            fish.setPadding(dp(8), dp(6), dp(8), dp(6));
            fish.setClickable(true);
            fish.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onFishTap();
                }
            });
            int type = Build.VERSION.SDK_INT >= 26
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            fishLp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT, type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT);
            fishLp.gravity = Gravity.TOP | Gravity.START;
        }
        placeFish();
        try {
            wm.addView(fish, fishLp);
        } catch (Exception e) {
            fishOn = false;
            return;
        }
        say("лови рыбку! 20 секунд");
        h.removeCallbacks(fishMove);
        h.postDelayed(fishMove, 700);
        h.removeCallbacks(fishEnd);
        h.postDelayed(fishEnd, 20000);
    }

    private void placeFish() {
        if (fishLp == null) return;
        fish.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int fw = Math.max(dp(48), fish.getMeasuredWidth());
        int fh = Math.max(dp(48), fish.getMeasuredHeight());
        int maxX = Math.max(dp(8), screenW - fw - dp(8));
        int maxY = Math.max(dp(80), screenH - fh - dp(160));
        fishLp.x = dp(8) + (int) (Math.random() * Math.max(1, maxX - dp(8)));
        fishLp.y = dp(80) + (int) (Math.random() * Math.max(1, maxY - dp(80)));
    }

    private void onFishTap() {
        if (!fishOn) return;
        fishScore++;
        if (pet != null) pet.playHappy();
        placeFish();
        try {
            wm.updateViewLayout(fish, fishLp);
        } catch (Exception ignored) {
        }
    }

    private final Runnable fishMove = new Runnable() {
        @Override
        public void run() {
            if (!fishOn) return;
            placeFish();
            try {
                wm.updateViewLayout(fish, fishLp);
            } catch (Exception ignored) {
            }
            h.postDelayed(this, 600 + (long) (Math.random() * 500));
        }
    };

    private final Runnable fishEnd = new Runnable() {
        @Override
        public void run() {
            endGame();
        }
    };

    private void reportScreenTime() {
        try {
            UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, 0);
            c.set(Calendar.MINUTE, 0);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            long now = System.currentTimeMillis();
            java.util.List<android.app.usage.UsageStats> list =
                    usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, c.getTimeInMillis(), now);
            long total = 0;
            if (list != null) {
                for (android.app.usage.UsageStats s : list) {
                    total += s.getTotalTimeInForeground();
                }
            }
            int mins = (int) (total / 60000L);
            String t = (mins / 60) + " ч " + (mins % 60) + " мин";
            String comment = mins > 240 ? ". многовато, отдохни" : ". нормально";
            if (!asleep) say("сегодня экран: " + t + comment);
        } catch (Exception ignored) {
        }
    }

    private void startFocus() {
        focusOn = true;
        focusUntil = System.currentTimeMillis() + 25 * 60 * 1000L;
        say("режим фокуса на 25 минут. я помолчу");
        h.removeCallbacks(focusEnd);
        h.postDelayed(focusEnd, 25 * 60 * 1000L);
    }

    private final Runnable focusEnd = new Runnable() {
        @Override
        public void run() {
            focusOn = false;
            say("25 минут прошли. перерыв!");
            if (pet != null) pet.playHappy();
            flyEmoji("✨");
        }
    };

    private void endGame() {
        if (!fishOn) return;
        fishOn = false;
        h.removeCallbacks(fishMove);
        h.removeCallbacks(fishEnd);
        if (fish != null) {
            try {
                wm.removeView(fish);
            } catch (Exception ignored) {
            }
        }
        int score = fishScore;
        fishScore = 0;
        if (score > 0) {
            say("поймал " + score + " рыбок!");
            addProgress(Math.min(10, score));
        } else {
            say("ни одной рыбки(");
        }
    }

    private boolean isNight() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        return hour >= 23 || hour < 6;
    }

    private void slidePetTo(int tx, int ty, long ms) {
        if (petLp == null) return;
        final int sx = petLp.x;
        final int sy = petLp.y;
        final int ex = tx;
        final int ey = ty;
        final long start = System.currentTimeMillis();
        final long dur = Math.max(200, ms);
        h.post(new Runnable() {
            @Override
            public void run() {
                if (petLp == null) return;
                float t = Math.min(1f, (System.currentTimeMillis() - start) / (float) dur);
                float e = t * t * (3f - 2f * t);
                petLp.x = (int) (sx + (ex - sx) * e);
                petLp.y = (int) (sy + (ey - sy) * e);
                try {
                    wm.updateViewLayout(pet, petLp);
                } catch (Exception ignored) {
                }
                if (t < 1f) {
                    h.postDelayed(this, 33);
                } else {
                    prefs.setPos(petLp.x, petLp.y);
                    updateCarrot();
                }
            }
        });
    }

    private void peekEdge() {
        if (petLp == null || pet == null) return;
        final int oldX = petLp.x;
        final int oldY = petLp.y;
        boolean left = Math.random() < 0.5;
        int target = left ? -(int) (sizePx * 0.55f) : screenW - (int) (sizePx * 0.45f);
        slidePetTo(target, petLp.y, 700);
        h.postDelayed(new Runnable() {
            @Override
            public void run() {
                slidePetTo(oldX, oldY, 800);
            }
        }, 8000);
    }

    private void flyEmoji(final String emoji) {
        if (flying || screenW <= 0) return;
        flying = true;
        final TextView v = new TextView(this);
        flyView = v;
        v.setText(emoji);
        v.setTextSize(26f);
        v.setGravity(Gravity.CENTER);
        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        final WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        v.measure(View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        final int fw = Math.max(dp(40), v.getMeasuredWidth());
        final int fh = Math.max(dp(40), v.getMeasuredHeight());
        final int y0 = dp(120) + (int) (Math.random() * Math.max(1, screenH / 2));
        lp.x = -fw;
        lp.y = y0;
        try {
            wm.addView(v, lp);
        } catch (Exception e) {
            flying = false;
            return;
        }
        final long start = System.currentTimeMillis();
        final long dur = 4500;
        h.post(new Runnable() {
            @Override
            public void run() {
                float t = Math.min(1f, (System.currentTimeMillis() - start) / (float) dur);
                lp.x = (int) (-fw + t * (screenW + 2 * fw));
                lp.y = y0 + (int) (Math.sin(t * 6.28f) * dp(28));
                try {
                    wm.updateViewLayout(v, lp);
                } catch (Exception ignored) {
                }
                if (t < 1f) {
                    h.postDelayed(this, 30);
                } else {
                    try {
                        wm.removeView(v);
                    } catch (Exception ignored) {
                    }
                    flyView = null;
                    flying = false;
                }
            }
        });
    }

    private final Runnable eventTick = new Runnable() {
        @Override
        public void run() {
            if (pet != null && !asleep && !dragging && !flinging && !petting
                    && !hidden && !menuOn && !fishOn && !bubbleOn && !wandering && !focusOn) {
                int r = (int) (Math.random() * 7);
                if (r == 0) {
                    say(flavor(MICRO));
                } else if (r == 1) {
                    pet.playHappy();
                    say("бабочка!");
                    flyEmoji("🦋");
                } else if (r == 2) {
                    pet.playHappy();
                    say(pick(GESTURE));
                } else if (r == 3) {
                    peekEdge();
                } else if (r == 4) {
                    say(pick(MEME));
                } else if (r == 5) {
                    if (prefs.trustLevel() >= 3) {
                        say(pick(TRUST_HIGH));
                    } else {
                        say(pick(MEME));
                    }
                } else {
                    say(pick(NOTES));
                }
            }
            h.postDelayed(this, 90000 + (long) (Math.random() * 90000));
        }
    };

    private final Runnable restoreWilbert = new Runnable() {
        @Override
        public void run() {
            if (!hidden) return;
            hidden = false;
            buildOverlay();
        }
    };

    private boolean hasUsageAccess() {
        try {
            AppOpsManager aom = (AppOpsManager) getSystemService(APP_OPS_SERVICE);
            int mode = aom.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private void detectApp() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(USAGE_STATS_SERVICE);
        if (usm == null) return;
        long now = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(now - 25000, now);
        if (events == null) return;
        UsageEvents.Event e = new UsageEvents.Event();
        String pkg = null;
        while (events.hasNextEvent()) {
            events.getNextEvent(e);
            if (e.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                pkg = e.getPackageName();
            }
        }
        if (pkg == null || pkg.equals(lastAppPkg)) return;
        lastAppPkg = pkg;
        String[] phrases = appPhrases.get(pkg);
        if (phrases == null) return;
        if (now - lastReactAt < 60000) return;
        lastReactAt = now;
        lastInteraction = now;
        if (asleep) setSleep(false, false);
        if (pet != null) pet.playCalm();
        say(phrases[(int) (Math.random() * phrases.length)]);
    }

    private final Runnable appCheck = new Runnable() {
        @Override
        public void run() {
            if (hasUsageAccess()) {
                detectApp();
            }
            h.postDelayed(this, 15000);
        }
    };

    private final Runnable idleCheck = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();
            if (!asleep && now - lastInteraction > 300000) {
                setSleep(true, isNight());
            }
            h.postDelayed(this, 5000);
        }
    };

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Intent stop = new Intent(this, PetService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 1, stop,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        Intent menuI = new Intent(this, PetService.class).setAction(ACTION_MENU);
        PendingIntent menuPi = PendingIntent.getService(this, 2, menuI,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("Wilbert рядом")
                .setContentText("Гуляет поверх экрана")
                .setOngoing(true)
                .setShowWhen(false)
                .setContentIntent(openPi)
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(this, R.drawable.ic_stat), "Меню", menuPi).build())
                .addAction(new Notification.Action.Builder(
                        Icon.createWithResource(this, R.drawable.ic_stat), "Убрать", stopPi).build())
                .build();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(NOTIF_ID, buildNotification());
        prefs.setRunning(true);

        if (ACTION_MENU.equals(action)) {
            if (hidden) return START_STICKY;
            if (pet == null) {
                if (!Settings.canDrawOverlays(this)) {
                    return START_STICKY;
                }
                buildOverlay();
            }
            showMenu();
            return START_STICKY;
        }

        if (ACTION_FEED.equals(action)) {
            if (hidden) hidden = false;
            if (pet == null && Settings.canDrawOverlays(this)) {
                buildOverlay();
            }
            feed();
            return START_STICKY;
        }

        if (ACTION_PLAY.equals(action)) {
            if (hidden) hidden = false;
            if (pet == null && Settings.canDrawOverlays(this)) {
                buildOverlay();
            }
            startGame();
            return START_STICKY;
        }

        if (ACTION_SLEEP.equals(action)) {
            if (hidden) hidden = false;
            if (pet == null && Settings.canDrawOverlays(this)) {
                buildOverlay();
            }
            if (asleep) {
                setSleep(false, false);
                say(pick(WAKE));
            } else {
                setSleep(true, false);
                say(pick(SLEEP));
            }
            WilbertWidget.update(this);
            return START_STICKY;
        }

        if (pet == null) {
            if (!Settings.canDrawOverlays(this)) {
                toast("Сначала разреши показ поверх приложений");
                stopSelf();
                return START_NOT_STICKY;
            }
            buildOverlay();
        } else if (ACTION_RELOAD.equals(action)) {
            loadPersona();
            outfit = prefs.outfit();
            holidayMode = prefs.holidayMode();
            holiday = effectiveHoliday();
            if (pet != null) {
                pet.setOutfit(outfit);
                pet.setHoliday(holiday);
            }
            applySize();
        }

        h.removeCallbacks(tick);
        h.postDelayed(tick, 5000);
        h.removeCallbacks(idleCheck);
        h.postDelayed(idleCheck, 5000);
        h.removeCallbacks(appCheck);
        h.postDelayed(appCheck, 15000);
        h.removeCallbacks(wanderTick);
        h.postDelayed(wanderTick, 20000);
        h.removeCallbacks(eventTick);
        h.postDelayed(eventTick, 60000);
        return START_STICKY;
    }

    private void buildOverlay() {
        if (hidden) return;
        Point p = new Point();
        wm.getDefaultDisplay().getRealSize(p);
        screenW = p.x;
        screenH = p.y;

        sizePx = (int) (prefs.sizeDp() * getResources().getDisplayMetrics().density);
        int maxSide = Math.min(screenW, screenH);
        if (sizePx > maxSide) sizePx = maxSide;

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        pet = new PetView(this, frames);
        pet.setListener(this);
        pet.setOutfit(outfit);
        pet.setHoliday(holiday);
        pet.setStage(stage);

        petLp = new WindowManager.LayoutParams(sizePx, sizePx, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        petLp.gravity = Gravity.TOP | Gravity.START;

        int px = prefs.x();
        int py = prefs.y();
        if (px < 0 || py < 0) {
            px = screenW - sizePx - dp(2);
            py = (int) (screenH * 0.62f);
        }
        petLp.x = clamp(px, 0, Math.max(0, screenW - sizePx));
        petLp.y = clamp(py, 0, Math.max(0, screenH - sizePx));

        hunger = prefs.hunger()
                + (System.currentTimeMillis() - prefs.lastUpdate()) / 3600000f * 8.4f;
        hunger = Math.min(100f, hunger);
        hungry = hunger >= 68f;
        asleep = prefs.asleep();

        try {
            wm.addView(pet, petLp);
        } catch (Exception e) {
            toast("Не получилось показать Wilbert: " + e.getClass().getSimpleName());
            stopSelf();
            return;
        }
        if (bubble == null) {
            buildBubble(type);
        }
        if (carrot == null) {
            buildCarrot(type);
        }

        updatePet();
    }

    private void buildBubble(int type) {
        bubble = new TextView(this);
        bubble.setTextSize(14f);
        bubble.setTextColor(0xFF101725);
        bubble.setPadding(dp(14), dp(9), dp(14), dp(9));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFF4F7FB);
        bg.setCornerRadius(dp(16));
        bg.setStroke(dp(1), 0xFFD6DFEC);
        bubble.setBackground(bg);
        bubble.setElevation(dp(6));
        bubble.setAlpha(0.98f);

        bubbleLp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        bubbleLp.gravity = Gravity.TOP | Gravity.START;
    }

    private void updatePet() {
        if (pet == null) return;
        pet.setAsleep(asleep);
        pet.setHungry(hungry);
        pet.setCharging(charging);
        updateCarrot();
    }

    private void buildCarrot(int type) {
        carrot = new CarrotBubbleView(this);
        carrotLp = new WindowManager.LayoutParams(
                dp(58), dp(66), type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        carrotLp.gravity = Gravity.TOP | Gravity.START;
    }

    private void updateCarrot() {
        if (carrot == null || petLp == null) return;
        boolean show = hungry && !asleep && !dragging && !bubbleOn;
        if (show) {
            int w = dp(58);
            int h = dp(66);
            carrotLp.x = clamp(petLp.x + sizePx / 2 - w / 2, dp(2), Math.max(dp(2), screenW - w - dp(2)));
            carrotLp.y = Math.max(dp(2), petLp.y - h + dp(10));
            if (!carrotOn) {
                try {
                    wm.addView(carrot, carrotLp);
                    carrotOn = true;
                } catch (Exception ignored) {
                }
            } else {
                try {
                    wm.updateViewLayout(carrot, carrotLp);
                } catch (Exception ignored) {
                }
            }
        } else if (carrotOn) {
            try {
                wm.removeView(carrot);
            } catch (Exception ignored) {
            }
            carrotOn = false;
        }
    }

    private void applySize() {
        int newDp = prefs.sizeDp();
        int newPx = (int) (newDp * getResources().getDisplayMetrics().density);
        if (newPx == sizePx) return;
        if (pet != null) {
            prefs.setPos(petLp.x, petLp.y);
            wm.removeView(pet);
            pet = null;
        }
        buildOverlay();
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long now = System.currentTimeMillis();
            hunger = Math.min(100f, hunger + 0.14f);
            boolean wasHungry = hungry;
            hungry = hunger >= 68f;
            if (wasHungry != hungry) updatePet();

            Calendar c = Calendar.getInstance();
            int hour = c.get(Calendar.HOUR_OF_DAY);
            boolean night = hour >= 23 || hour < 6;
            if (night && !asleep && now - lastInteraction > 20 * 60 * 1000L) {
                setSleep(true, true);
            }
            if (!night && asleep && autoSleep) {
                setSleep(false, true);
                say(pick(DREAMS));
            }

            prefs.setHunger(hunger);
            prefs.setLastUpdate(now);
            checkTimeGreetings();
            maybeAutoPersona();
            int hour2 = c.get(Calendar.HOUR_OF_DAY);
            int day = c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR);
            if (hour2 >= 9 && hour2 <= 21) {
                int slot = day * 10 + (hour2 - 9) / 3;
                if (prefs.lastWaterSlot() != slot) {
                    prefs.setLastWaterSlot(slot);
                    if (!asleep) say(pick(WATER));
                }
            }
            if (hour2 >= 20 && hour2 <= 22 && prefs.lastReportDay() != day && hasUsageAccess()) {
                prefs.setLastReportDay(day);
                reportScreenTime();
            }
            holidayMode = prefs.holidayMode();
            int hday = effectiveHoliday();
            if (hday != holiday) {
                holiday = hday;
                if (pet != null) pet.setHoliday(hday);
            }
            if (now - prefs.lastWeatherAt() > 3 * 3600 * 1000L) {
                fetchWeather();
            }
            h.postDelayed(this, 60000);
        }
    };

    private void setSleep(boolean value, boolean auto) {
        asleep = value;
        autoSleep = auto;
        prefs.setAsleep(value);
        if (pet != null) {
            pet.setAsleep(value);
            if (!value) pet.playCalm();
        }
        if (petLp != null && !hidden) {
            if (value && auto && isNight()) {
                if (dayX < 0) {
                    dayX = petLp.x;
                    dayY = petLp.y;
                }
                slidePetTo(screenW - sizePx - dp(2), screenH - sizePx - dp(2), 700);
            } else if (!value && dayX >= 0) {
                slidePetTo(dayX, dayY, 700);
                dayX = -1;
            }
        }
        if (value) {
            h.removeCallbacks(hideBubble);
            hideBubble.run();
        }
        updateCarrot();
    }

    private void onSingleTap() {
        lastInteraction = System.currentTimeMillis();
        prefs.addTap();
        prefs.logDiary("taps");
        if (asleep) {
            setSleep(false, false);
            say(pick(WAKE));
        } else if (hungry) {
            feed();
        } else {
            long now = System.currentTimeMillis();
            if (now - tapWindowStart > 10000) {
                tapWindowStart = now;
                tapSeq = 0;
            }
            tapSeq++;
            if (tapSeq >= 10) {
                tapSeq = 0;
                pet.playAngry();
                say(pick(ANGRY));
            } else {
                pet.playSmirk();
                say(flavor(TAP));
            }
            checkAchievements();
        }
    }

    private final Runnable petTalk = new Runnable() {
        @Override
        public void run() {
            if (!petting) return;
            say(flavor(PETTED));
            h.postDelayed(this, 5000);
        }
    };

    private void onBattery(Intent intent) {
        int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean plugged = status == BatteryManager.BATTERY_STATUS_CHARGING
                || status == BatteryManager.BATTERY_STATUS_FULL;
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = level >= 0 && scale > 0 ? level * 100 / scale : -1;
        if (pct >= 0) batteryPercent = pct;

        if (plugged) {
            lowWarned = false;
        } else if (pct >= 0 && pct <= 15 && !lowWarned && !asleep && bubble != null) {
            lowWarned = true;
            if (pet != null) pet.playSad();
            say(pick(LOW_BATTERY));
        } else if (pct > 30) {
            lowWarned = false;
        }

        if (!batterySeen) {
            batterySeen = true;
            charging = plugged;
            updatePet();
            return;
        }
        if (plugged == charging) return;
        charging = plugged;
        updatePet();
        if (asleep) return;
        if (plugged) {
            if (pet != null) pet.playHappy();
            prefs.addCharge();
            prefs.addTaskCharge();
            prefs.logDiary("charges");
            addProgress(2);
            checkTasks();
            say(pick(CHARGE));
        } else {
            say(pick(UNPLUG));
        }
    }

    private void say(String text) {
        if (bubble == null || hidden) return;
        bubble.setText(text);
        int maxW = Math.max(dp(80), screenW - dp(32));
        bubble.measure(View.MeasureSpec.makeMeasureSpec(maxW, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int bw = bubble.getMeasuredWidth();
        int bh = bubble.getMeasuredHeight();

        int bx = petLp.x + sizePx / 2 - bw / 2;
        bx = clamp(bx, dp(8), Math.max(dp(8), screenW - bw - dp(8)));
        int by = petLp.y - bh - dp(10);
        if (by < dp(6)) {
            by = petLp.y + sizePx + dp(6);
        }
        bubbleLp.x = bx;
        bubbleLp.y = by;

        if (!bubbleOn) {
            try {
                wm.addView(bubble, bubbleLp);
                bubbleOn = true;
            } catch (Exception ignored) {
            }
        } else {
            try {
                wm.updateViewLayout(bubble, bubbleLp);
            } catch (Exception ignored) {
            }
        }
        updateCarrot();
        h.removeCallbacks(hideBubble);
        h.postDelayed(hideBubble, 3000);
    }

    private final Runnable hideBubble = new Runnable() {
        @Override
        public void run() {
            if (bubbleOn && bubble != null) {
                try {
                    wm.removeView(bubble);
                } catch (Exception ignored) {
                }
                bubbleOn = false;
            }
            updateCarrot();
        }
    };

    @Override
    public void onDragStart(float rawX, float rawY) {
        stopFling();
        stopWander();
        grabX = rawX - petLp.x;
        grabY = rawY - petLp.y;
        dragging = true;
        hideBubble.run();
    }

    @Override
    public void onDrag(float rawX, float rawY) {
        petLp.x = clamp((int) (rawX - grabX), 0, Math.max(0, screenW - sizePx));
        petLp.y = clamp((int) (rawY - grabY), 0, Math.max(0, screenH - sizePx));
        try {
            wm.updateViewLayout(pet, petLp);
        } catch (Exception ignored) {
        }
        lastInteraction = System.currentTimeMillis();
    }

    @Override
    public void onDragEnd(float vx, float vy) {
        prefs.setPos(petLp.x, petLp.y);
        lastInteraction = System.currentTimeMillis();
        dragging = false;
        updateCarrot();
        if (Math.hypot(vx, vy) > 800f) {
            startFling(vx, vy);
        }
    }

    private void startFling(float vx, float vy) {
        flinging = true;
        flingVx = vx * 0.9f;
        flingVy = vy * 0.9f;
        flingLast = System.currentTimeMillis();
        h.removeCallbacks(flingStep);
        h.post(flingStep);
    }

    private void stopFling() {
        if (!flinging) return;
        flinging = false;
        h.removeCallbacks(flingStep);
        if (petLp != null) prefs.setPos(petLp.x, petLp.y);
    }

    private final Runnable flingStep = new Runnable() {
        @Override
        public void run() {
            if (!flinging || pet == null) return;
            long now = System.currentTimeMillis();
            float dt = Math.min(0.05f, (now - flingLast) / 1000f);
            flingLast = now;
            flingVy += 2600f * dt;
            petLp.x += flingVx * dt;
            petLp.y += flingVy * dt;
            int maxX = Math.max(0, screenW - sizePx);
            int maxY = Math.max(0, screenH - sizePx);
            if (petLp.x < 0) {
                petLp.x = 0;
                flingVx = Math.abs(flingVx) * 0.6f;
            } else if (petLp.x > maxX) {
                petLp.x = maxX;
                flingVx = -Math.abs(flingVx) * 0.6f;
            }
            if (petLp.y < 0) {
                petLp.y = 0;
                flingVy = Math.abs(flingVy) * 0.5f;
            } else if (petLp.y > maxY) {
                petLp.y = maxY;
                if (Math.abs(flingVy) < 220f) {
                    flingVy = 0;
                    flingVx *= 0.8f;
                } else {
                    flingVy = -Math.abs(flingVy) * 0.45f;
                }
            }
            try {
                wm.updateViewLayout(pet, petLp);
            } catch (Exception ignored) {
            }
            boolean onFloor = petLp.y >= maxY;
            if (onFloor && flingVy == 0 && Math.abs(flingVx) < 40f) {
                stopFling();
                return;
            }
            h.postDelayed(this, 16);
        }
    };

    private void stopWander() {
        if (!wandering) return;
        wandering = false;
        h.removeCallbacks(wanderStep);
        if (petLp != null) prefs.setPos(petLp.x, petLp.y);
    }

    private final Runnable wanderTick = new Runnable() {
        @Override
        public void run() {
            if (pet != null && !asleep && !dragging && !flinging && !petting
                    && !hidden && !menuOn && !bubbleOn && petLp != null) {
                startWander();
            }
            h.postDelayed(this, 25000 + (long) (Math.random() * 25000));
        }
    };

    private void startWander() {
        wandering = true;
        wanderFromX = petLp.x;
        wanderFromY = petLp.y;
        int maxX = Math.max(0, screenW - sizePx);
        int maxY = Math.max(0, screenH - sizePx);
        wanderToX = petLp.x + (float) (Math.random() * 2 - 1) * dp(90);
        wanderToY = petLp.y + (float) (Math.random() * 2 - 1) * dp(50);
        wanderToX = clamp((int) wanderToX, 0, maxX);
        wanderToY = clamp((int) wanderToY, 0, maxY);
        wanderStart = System.currentTimeMillis();
        h.removeCallbacks(wanderStep);
        h.post(wanderStep);
    }

    private final Runnable wanderStep = new Runnable() {
        @Override
        public void run() {
            if (!wandering || pet == null) return;
            float t = Math.min(1f, (System.currentTimeMillis() - wanderStart) / 2600f);
            float ease = t * t * (3f - 2f * t);
            petLp.x = (int) (wanderFromX + (wanderToX - wanderFromX) * ease);
            petLp.y = (int) (wanderFromY + (wanderToY - wanderFromY) * ease);
            try {
                wm.updateViewLayout(pet, petLp);
            } catch (Exception ignored) {
            }
            if (t >= 1f) {
                wandering = false;
                prefs.setPos(petLp.x, petLp.y);
                updateCarrot();
                return;
            }
            h.postDelayed(this, 33);
        }
    };

    @Override
    public void onTap() {
        onSingleTap();
    }

    @Override
    public void onPetStart() {
        lastInteraction = System.currentTimeMillis();
        petting = true;
        if (asleep) {
            setSleep(false, false);
            say(pick(WAKE));
        }
        h.removeCallbacks(petTalk);
        h.postDelayed(petTalk, 900);
    }

    @Override
    public void onPetEnd() {
        petting = false;
        h.removeCallbacks(petTalk);
        lastInteraction = System.currentTimeMillis();
        prefs.addPet();
        prefs.addTaskPet();
        prefs.logDiary("pets");
        addProgress(2);
        checkTasks();
    }

    private String pick(String[] list) {
        return list[(int) (Math.random() * list.length)];
    }

    private String flavor(String[] base) {
        double r = Math.random();
        int trust = prefs.trustLevel();
        if (trust >= 5 && r < 0.06) return pick(TRUST_TOP);
        if (trust >= 3 && r < 0.12) return pick(TRUST_HIGH);
        if (trust >= 2 && r < 0.22) return pick(MEME);
        return pick(base);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (pet == null || petLp == null) return;
        Point p = new Point();
        wm.getDefaultDisplay().getRealSize(p);
        screenW = p.x;
        screenH = p.y;
        stopFling();
        stopWander();
        hideBubble.run();
        if (menuOn) hideMenu.run();
        petLp.x = clamp(petLp.x, 0, Math.max(0, screenW - sizePx));
        petLp.y = clamp(petLp.y, 0, Math.max(0, screenH - sizePx));
        try {
            wm.updateViewLayout(pet, petLp);
        } catch (Exception ignored) {
        }
        prefs.setPos(petLp.x, petLp.y);
        updateCarrot();
        if (fishOn && fishLp != null) placeFish();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        current = null;
        h.removeCallbacksAndMessages(null);
        hideMenu.run();
        if (weatherExec != null) {
            weatherExec.shutdownNow();
        }
        if (fishOn) {
            fishOn = false;
            h.removeCallbacks(fishMove);
            h.removeCallbacks(fishEnd);
            if (fish != null) {
                try {
                    wm.removeView(fish);
                } catch (Exception ignored) {
                }
            }
        }
        if (flying && flyView != null) {
            try {
                wm.removeView(flyView);
            } catch (Exception ignored) {
            }
            flyView = null;
            flying = false;
        }
        if (pet != null) {
            try {
                wm.removeView(pet);
            } catch (Exception ignored) {
            }
            pet = null;
        }
        if (bubbleOn && bubble != null) {
            try {
                wm.removeView(bubble);
            } catch (Exception ignored) {
            }
            bubbleOn = false;
        }
        if (carrotOn && carrot != null) {
            try {
                wm.removeView(carrot);
            } catch (Exception ignored) {
            }
            carrotOn = false;
        }
        if (batteryRx != null) {
            try {
                unregisterReceiver(batteryRx);
            } catch (Exception ignored) {
            }
        }
        prefs.setRunning(false);
        stopForeground(true);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
