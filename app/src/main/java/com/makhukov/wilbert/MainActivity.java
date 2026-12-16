package com.makhukov.wilbert;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.LinearInterpolator;
import android.view.animation.TranslateAnimation;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final int BG = 0xFF0E1422;
    private static final int CARD = 0xFF131D30;
    private static final int ACCENT = 0xFF2F6BFF;

    private PetPrefs prefs;
    private TextView status;
    private TextView sizeLabel;
    private TextView grant;
    private TextView usageGrant;
    private TextView notifGrant;
    private TextView diary;
    private TextView outfitBtn;
    private TextView favBtn;
    private TextView holidayBtn;
    private static final String[] OUTFITS = {"нет", "шапка", "шарф", "зонт", "колпак"};
    private static final String[] FOODS = {"рыбка", "морковка", "печенье"};
    private static final String[] HOLIDAYS = {"авто", "нет", "Новый год", "Хэллоуин"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new PetPrefs(this);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        buildUi();
        maybeAskNotifications();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28));
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView kicker = text("ПИТОМЕЦ", 12, 0xFF6F86B0);
        kicker.setLetterSpacing(0.18f);
        root.addView(kicker);

        TextView title = text("Wilbert", 36, 0xFFF2F6FF);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(4), 0, 0);
        root.addView(title);

        TextView sub = text("живёт поверх экрана, как настоящий", 15, 0xFF8FA4C8);
        sub.setPadding(0, dp(2), 0, dp(18));
        root.addView(sub);

        // превью
        LinearLayout frame = new LinearLayout(this);
        frame.setGravity(Gravity.CENTER);
        GradientDrawable frameBg = new GradientDrawable();
        frameBg.setColor(0xFF101A2C);
        frameBg.setCornerRadius(dp(24));
        frameBg.setStroke(dp(1), 0xFF223252);
        frame.setBackground(frameBg);
        frame.setPadding(dp(10), dp(10), dp(10), dp(10));
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(250));
        root.addView(frame, fp);

        ImageView preview = new ImageView(this);
        try {
            Bitmap b = BitmapFactory.decodeStream(getAssets().open("wilbert_rest.png"));
            preview.setImageBitmap(b);
        } catch (Exception ignored) {
        }
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        frame.addView(preview, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TranslateAnimation swim = new TranslateAnimation(0, 0, 0, -dp(12));
        swim.setDuration(1700);
        swim.setRepeatMode(Animation.REVERSE);
        swim.setRepeatCount(Animation.INFINITE);
        swim.setInterpolator(new LinearInterpolator());
        preview.startAnimation(swim);

        // статус
        status = text("", 14, 0xFF9FB4D8);
        status.setPadding(0, dp(18), 0, dp(6));
        root.addView(status);

        // кнопки
        grant = button("Разрешить показ поверх приложений", ACCENT, Color.WHITE);
        grant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Не открылось, поищи разрешение вручную",
                            Toast.LENGTH_LONG).show();
                }
            }
        });
        root.addView(grant, buttonParams());

        usageGrant = button("Доступ к статистике приложений", 0xFF1D2B47, 0xFFCBD8F0);
        usageGrant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Не открылось, поищи «Доступ к данным об использовании»",
                            Toast.LENGTH_LONG).show();
                }
            }
        });
        root.addView(usageGrant, buttonParams());

        notifGrant = button("Доступ к уведомлениям", 0xFF1D2B47, 0xFFCBD8F0);
        notifGrant.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "Не открылось, поищи «Доступ к уведомлениям»",
                            Toast.LENGTH_LONG).show();
                }
            }
        });
        root.addView(notifGrant, buttonParams());

        outfitBtn = button("Одежда: " + OUTFITS[Math.min(OUTFITS.length - 1, prefs.outfit())],
                0xFF1D2B47, 0xFFCBD8F0);
        outfitBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setOutfit((prefs.outfit() + 1) % OUTFITS.length);
                refresh();
                reloadService();
            }
        });
        root.addView(outfitBtn, buttonParams());

        favBtn = button("Любимая еда: " + FOODS[Math.min(FOODS.length - 1, prefs.favoriteFood())],
                0xFF1D2B47, 0xFFCBD8F0);
        favBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setFavoriteFood((prefs.favoriteFood() + 1) % FOODS.length);
                refresh();
            }
        });
        root.addView(favBtn, buttonParams());

        holidayBtn = button("Праздник: " + HOLIDAYS[Math.min(HOLIDAYS.length - 1, prefs.holidayMode())],
                0xFF1D2B47, 0xFFCBD8F0);
        holidayBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setHolidayMode((prefs.holidayMode() + 1) % HOLIDAYS.length);
                refresh();
                reloadService();
            }
        });
        root.addView(holidayBtn, buttonParams());

        TextView collectionBtn = button("Коллекция: стадии, доверие, достижения", 0xFF2F6BFF, Color.WHITE);
        collectionBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, CollectionActivity.class));
            }
        });
        root.addView(collectionBtn, buttonParams());

        TextView start = button("Выпустить Wilbert", 0xFF1D2B47, 0xFFF2F6FF);
        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startPet();
            }
        });
        root.addView(start, buttonParams());

        TextView stop = button("Убрать с экрана", 0xFF2A1B22, 0xFFFF9A9A);
        stop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopService(new Intent(MainActivity.this, PetService.class));
                prefs.setRunning(false);
                refresh();
            }
        });
        root.addView(stop, buttonParams());

        // размер
        sizeLabel = text("", 14, 0xFF9FB4D8);
        sizeLabel.setPadding(0, dp(22), 0, dp(8));
        root.addView(sizeLabel);

        SeekBar bar = new SeekBar(this);
        bar.setMax(132);
        bar.setProgress(Math.max(0, Math.min(132, prefs.sizeDp() - 48)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int size = 48 + progress;
                sizeLabel.setText("Размер: " + size + " dp");
                if (fromUser) {
                    prefs.setSizeDp(size);
                    if (prefs.running()) {
                        try {
                            startService(new Intent(MainActivity.this, PetService.class)
                                    .setAction(PetService.ACTION_RELOAD));
                        } catch (Exception ignored) {
                        }
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        root.addView(bar);

        TextView hint = text("Сам засыпает через 5 минут без внимания и ночью с 23 до 6. Тап будит.\n"
                + "Тап: реакция, а если голоден, то кормление.\n"
                + "Зажми и подержи: погладить, он жмурится и краснеет.\n"
                + "Меню: кнопка в уведомлении. 10 тапов подряд: злится.\n"
                + "Тяни пальцем, чтобы перенести. Позиция запоминается.\n"
                + "С доступом к статистике комментирует открытые приложения.", 13, 0xFF6F86B0);
        hint.setPadding(0, dp(18), 0, 0);
        root.addView(hint);

        diary = text("", 12, 0xFF8FA4C8);
        diary.setPadding(0, dp(14), 0, 0);
        root.addView(diary);

        TextView credit = text("Графика: Wilber, официальный талисман GIMP (gimp.org)",
                11, 0xFF4E6284);
        credit.setPadding(0, dp(26), 0, 0);
        root.addView(credit);

        setContentView(scroll);
    }

    private void refresh() {
        boolean perm = Settings.canDrawOverlays(this);
        boolean run = prefs.running();
        if (!perm) {
            status.setText("Нет разрешения. Без него Wilbert не сможет висеть над другими приложениями.");
            status.setTextColor(0xFFFFB86B);
            grant.setVisibility(View.VISIBLE);
        } else if (run) {
            status.setText("Wilbert уже гуляет по экрану. Смотри, не наступи.");
            status.setTextColor(0xFF7FD1A0);
            grant.setVisibility(View.GONE);
        } else {
            status.setText("Разрешение есть. Можно выпускать.");
            status.setTextColor(0xFF9FB4D8);
            grant.setVisibility(View.GONE);
        }
        sizeLabel.setText("Размер: " + prefs.sizeDp() + " dp");
        status.append("\nУровень " + prefs.level() + " · поглаживаний: " + prefs.pets()
                + " · дней вместе: " + prefs.daysTogether());
        status.append("\nХарактер: " + Phrases.name(prefs.persona()) + " (меняется сам)");
        status.append("\nСтадия: " + PetService.STAGE_NAMES[Math.min(4, prefs.stage() - 1)]);
        status.append("\nДоверие: " + prefs.trustName() + " (" + prefs.trustLevel() + "/5)");
        status.append("\n" + prefs.tasksText());
        String d = prefs.diaryText(7);
        if (diary != null) {
            diary.setText(d.isEmpty() ? "Дневник пока пуст" : "Дневник:\n" + d);
        }
        usageGrant.setVisibility(hasUsageAccess() ? View.GONE : View.VISIBLE);
        notifGrant.setVisibility(hasNotificationAccess() ? View.GONE : View.VISIBLE);
        if (outfitBtn != null) {
            outfitBtn.setText("Одежда: " + OUTFITS[Math.min(OUTFITS.length - 1, prefs.outfit())]);
        }
        if (favBtn != null) {
            favBtn.setText("Любимая еда: " + FOODS[Math.min(FOODS.length - 1, prefs.favoriteFood())]);
        }
        if (holidayBtn != null) {
            holidayBtn.setText("Праздник: " + HOLIDAYS[Math.min(HOLIDAYS.length - 1, prefs.holidayMode())]);
        }
    }

    private void reloadService() {
        if (!prefs.running()) return;
        try {
            startService(new Intent(this, PetService.class).setAction(PetService.ACTION_RELOAD));
        } catch (Exception ignored) {
        }
    }

    private boolean hasNotificationAccess() {
        try {
            String flat = Settings.Secure.getString(getContentResolver(),
                    "enabled_notification_listeners");
            return flat != null && flat.contains(getPackageName());
        } catch (Exception e) {
            return false;
        }
    }

    private boolean hasUsageAccess() {
        try {
            android.app.AppOpsManager aom = (android.app.AppOpsManager)
                    getSystemService(APP_OPS_SERVICE);
            int mode = aom.checkOpNoThrow(android.app.AppOpsManager.OPSTR_GET_USAGE_STATS,
                    android.os.Process.myUid(), getPackageName());
            return mode == android.app.AppOpsManager.MODE_ALLOWED;
        } catch (Exception e) {
            return false;
        }
    }

    private void startPet() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Сначала дай разрешение на показ поверх приложений",
                    Toast.LENGTH_LONG).show();
            return;
        }
        maybeAskNotifications();
        Intent i = new Intent(this, PetService.class).setAction(PetService.ACTION_START);
        startForegroundService(i);
        prefs.setRunning(true);
        Toast.makeText(this, "Wilbert выходит на экран", Toast.LENGTH_SHORT).show();
        status.postDelayed(new Runnable() {
            @Override
            public void run() {
                refresh();
            }
        }, 600);
    }

    private void maybeAskNotifications() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 11);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private TextView button(String s, int bg, int fg) {
        TextView b = text(s, 16, fg);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(18), dp(15), dp(18), dp(15));
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(dp(14));
        b.setBackground(d);
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(10);
        return lp;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
