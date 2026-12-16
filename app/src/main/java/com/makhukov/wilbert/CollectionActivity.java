package com.makhukov.wilbert;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Коллекция: стадии, доверие, достижения, одежда и еда.
 */
public class CollectionActivity extends Activity {

    private static final int BG = 0xFF0E1422;
    private static final int CARD = 0xFF131D30;

    private static final String[][] ACH = {
            {"first_pet", "Первое поглаживание"},
            {"pet_10", "10 поглаживаний"},
            {"pet_50", "50 поглаживаний"},
            {"feed_10", "10 кормлений"},
            {"tap_100", "100 тапов"},
            {"charge_5", "5 зарядок"},
            {"days_3", "3 дня вместе"},
            {"level_5", "5 уровень"}
    };
    private static final String[] OUTFITS = {"без одежды", "шапка", "шарф", "зонт", "колпак"};
    private static final String[] FOODS = {"рыбка", "морковка", "печенье"};
    private static final String[] TRUST = {"знакомые", "приятели", "друзья", "близкие", "родные"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PetPrefs p = new PetPrefs(this);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(28), dp(24), dp(28));

        TextView kicker = text("КОЛЛЕКЦИЯ", 12, 0xFF6F86B0);
        kicker.setLetterSpacing(0.18f);
        root.addView(kicker);
        TextView title = text("Wilbert", 34, 0xFFF2F6FF);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        StringBuilder sb = new StringBuilder();
        sb.append("Уровень ").append(p.level()).append(" · опыт ").append(p.exp()).append("\n");
        sb.append("Стадия: ").append(PetService.STAGE_NAMES[Math.min(4, p.stage() - 1)]).append("\n");
        sb.append("Характер: ").append(Phrases.name(p.persona())).append("\n");
        sb.append("Доверие: ").append(p.trustName()).append(" · ").append(p.trustPoints()).append(" очков\n");
        sb.append("Дней вместе: ").append(p.daysTogether()).append("\n");
        sb.append("Поглаживаний: ").append(p.pets()).append("\n");
        sb.append("Кормлений: ").append(p.feeds()).append("\n");
        sb.append("Тапов: ").append(p.taps()).append("\n");
        sb.append("Зарядок: ").append(p.charges());
        addCard(root, "Сейчас", sb.toString());

        StringBuilder st = new StringBuilder();
        int stage = p.stage();
        for (int i = 0; i < PetService.STAGE_NAMES.length; i++) {
            int n = i + 1;
            st.append(n <= stage ? "✓ " : "· ").append(PetService.STAGE_NAMES[i]);
            if (n == stage) st.append("  ← сейчас");
            st.append("\n");
        }
        addCard(root, "Стадии роста", st.toString().trim());

        StringBuilder tr = new StringBuilder();
        int level = p.trustLevel();
        for (int i = 0; i < TRUST.length; i++) {
            int n = i + 1;
            tr.append(n <= level ? "✓ " : "· ").append(TRUST[i]);
            if (n == level) tr.append("  ← сейчас");
            tr.append("\n");
        }
        addCard(root, "Уровни доверия", tr.toString().trim());

        StringBuilder ach = new StringBuilder();
        for (String[] a : ACH) {
            boolean ok = p.isUnlocked(a[0]);
            ach.append(ok ? "✓ " : "· ").append(a[1]).append("\n");
        }
        addCard(root, "Достижения", ach.toString().trim());

        StringBuilder of = new StringBuilder();
        int curOutfit = p.outfit();
        for (int i = 0; i < OUTFITS.length; i++) {
            of.append(i == curOutfit ? "✓ " : "· ").append(OUTFITS[i]);
            if (i == curOutfit) of.append("  ← надето");
            of.append("\n");
        }
        addCard(root, "Одежда", of.toString().trim());

        StringBuilder fd = new StringBuilder();
        int fav = p.favoriteFood();
        for (int i = 0; i < FOODS.length; i++) {
            fd.append(i == fav ? "★ " : "· ").append(FOODS[i]);
            if (i == fav) fd.append("  ← любимая");
            fd.append("\n");
        }
        addCard(root, "Еда", fd.toString().trim());

        String d = p.diaryText(7);
        addCard(root, "Дневник за неделю", d.isEmpty() ? "Пока пусто" : d);

        TextView back = button("Назад");
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        root.addView(back, lp);

        scroll.addView(root);
        setContentView(scroll);
    }

    private void addCard(LinearLayout root, String heading, String body) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(1), 0xFF223252);
        card.setBackground(bg);

        TextView h = text(heading, 14, 0xFF9FB4D8);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(h);
        TextView b = text(body, 14, 0xFFE6EEFC);
        b.setPadding(0, dp(6), 0, 0);
        b.setLineSpacing(dp(2), 1f);
        card.addView(b);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        root.addView(card, lp);
    }

    private TextView text(String s, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    private TextView button(String s) {
        TextView b = text(s, 16, 0xFFF2F6FF);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(18), dp(14), dp(18), dp(14));
        GradientDrawable d = new GradientDrawable();
        d.setColor(0xFF2F6BFF);
        d.setCornerRadius(dp(14));
        b.setBackground(d);
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
