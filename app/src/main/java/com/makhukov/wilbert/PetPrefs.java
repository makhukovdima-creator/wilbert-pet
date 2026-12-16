package com.makhukov.wilbert;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class PetPrefs {
    private static final String NAME = "wilbert";
    private final SharedPreferences sp;

    public PetPrefs(Context c) {
        sp = c.getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    public float hunger() {
        return sp.getFloat("hunger", 15f);
    }

    public void setHunger(float v) {
        sp.edit().putFloat("hunger", v).apply();
    }

    public long lastUpdate() {
        return sp.getLong("lastUpdate", System.currentTimeMillis());
    }

    public void setLastUpdate(long t) {
        sp.edit().putLong("lastUpdate", t).apply();
    }

    public int x() {
        return sp.getInt("x", -1);
    }

    public int y() {
        return sp.getInt("y", -1);
    }

    public void setPos(int x, int y) {
        sp.edit().putInt("x", x).putInt("y", y).apply();
    }

    public int sizeDp() {
        return sp.getInt("size2", 96);
    }

    public void setSizeDp(int v) {
        sp.edit().putInt("size2", v).apply();
    }

    public int persona() {
        return sp.getInt("persona", 0);
    }

    public void setPersona(int v) {
        sp.edit().putInt("persona", v).apply();
    }

    public int outfit() {
        return sp.getInt("outfit", 0);
    }

    public void setOutfit(int v) {
        sp.edit().putInt("outfit", v).apply();
    }

    public int favoriteFood() {
        return sp.getInt("favoriteFood", 0);
    }

    public void setFavoriteFood(int v) {
        sp.edit().putInt("favoriteFood", v).apply();
    }

    public int holidayMode() {
        return sp.getInt("holidayMode", 0);
    }

    public void setHolidayMode(int v) {
        sp.edit().putInt("holidayMode", v).apply();
    }

    public int manualPersonaDay() {
        return sp.getInt("manualPersonaDay", 0);
    }

    public void setManualPersonaDay(int v) {
        sp.edit().putInt("manualPersonaDay", v).apply();
    }

    public int autoPersonaDay() {
        return sp.getInt("autoPersonaDay", 0);
    }

    public void setAutoPersonaDay(int v) {
        sp.edit().putInt("autoPersonaDay", v).apply();
    }

    public boolean asleep() {
        return sp.getBoolean("asleep", false);
    }

    public void setAsleep(boolean v) {
        sp.edit().putBoolean("asleep", v).apply();
    }

    public boolean running() {
        return sp.getBoolean("running", false);
    }

    public void setRunning(boolean v) {
        sp.edit().putBoolean("running", v).apply();
    }

    public void ensureFirstRun(long now) {
        if (sp.getLong("firstRun", 0) == 0) {
            sp.edit().putLong("firstRun", now).apply();
        }
    }

    public long firstRun() {
        return sp.getLong("firstRun", System.currentTimeMillis());
    }

    public int daysTogether() {
        long first = firstRun();
        return (int) ((System.currentTimeMillis() - first) / 86400000L) + 1;
    }

    public int trustPoints() {
        return pets() + feeds() * 2 + daysTogether() * 5 + charges() * 2;
    }

    public int trustLevel() {
        int p = trustPoints();
        if (p < 10) return 1;
        if (p < 30) return 2;
        if (p < 60) return 3;
        if (p < 120) return 4;
        return 5;
    }

    public String trustName() {
        switch (trustLevel()) {
            case 1:
                return "знакомые";
            case 2:
                return "приятели";
            case 3:
                return "друзья";
            case 4:
                return "близкие";
            default:
                return "родные";
        }
    }

    public int stage() {
        int lv = level();
        if (lv <= 2) return 1;
        if (lv <= 5) return 2;
        if (lv <= 9) return 3;
        if (lv <= 14) return 4;
        return 5;
    }

    public int lastTrustLevel() {
        return sp.getInt("lastTrustLevel", 1);
    }

    public void setLastTrustLevel(int v) {
        sp.edit().putInt("lastTrustLevel", v).apply();
    }

    public int lastWaterSlot() {
        return sp.getInt("lastWaterSlot", -1);
    }

    public void setLastWaterSlot(int v) {
        sp.edit().putInt("lastWaterSlot", v).apply();
    }

    public int lastReportDay() {
        return sp.getInt("lastReportDay", 0);
    }

    public void setLastReportDay(int v) {
        sp.edit().putInt("lastReportDay", v).apply();
    }

    public int lastDay() {
        return sp.getInt("lastDay", 0);
    }

    public void setLastDay(int v) {
        sp.edit().putInt("lastDay", v).apply();
    }

    public int pets() {
        return sp.getInt("pets", 0);
    }

    public int addPet() {
        int v = pets() + 1;
        sp.edit().putInt("pets", v).apply();
        return v;
    }

    public int taps() {
        return sp.getInt("taps", 0);
    }

    public int addTap() {
        int v = taps() + 1;
        sp.edit().putInt("taps", v).apply();
        return v;
    }

    public int feeds() {
        return sp.getInt("feeds", 0);
    }

    public int addFeed() {
        int v = feeds() + 1;
        sp.edit().putInt("feeds", v).apply();
        return v;
    }

    public int charges() {
        return sp.getInt("charges", 0);
    }

    public int addCharge() {
        int v = charges() + 1;
        sp.edit().putInt("charges", v).apply();
        return v;
    }

    public int exp() {
        return sp.getInt("exp", 0);
    }

    public int addExp(int d) {
        int v = exp() + d;
        sp.edit().putInt("exp", v).apply();
        return v;
    }

    public int level() {
        return 1 + exp() / 30;
    }

    public boolean unlock(String key) {
        if (sp.getBoolean("ach_" + key, false)) return false;
        sp.edit().putBoolean("ach_" + key, true).apply();
        return true;
    }

    public boolean isUnlocked(String key) {
        return sp.getBoolean("ach_" + key, false);
    }

    public int lastMorningDay() {
        return sp.getInt("lastMorning", 0);
    }

    public void setLastMorningDay(int v) {
        sp.edit().putInt("lastMorning", v).apply();
    }

    public int lastEveningDay() {
        return sp.getInt("lastEvening", 0);
    }

    public void setLastEveningDay(int v) {
        sp.edit().putInt("lastEvening", v).apply();
    }

    public void resetTasksIfNewDay(int day) {
        if (sp.getInt("taskDay", 0) == day) return;
        sp.edit()
                .putInt("taskDay", day)
                .putInt("taskPets", 0)
                .putInt("taskFeeds", 0)
                .putInt("taskCharges", 0)
                .putBoolean("taskRewarded", false)
                .apply();
    }

    public int taskPets() {
        return sp.getInt("taskPets", 0);
    }

    public void addTaskPet() {
        sp.edit().putInt("taskPets", taskPets() + 1).apply();
    }

    public int taskFeeds() {
        return sp.getInt("taskFeeds", 0);
    }

    public void addTaskFeed() {
        sp.edit().putInt("taskFeeds", taskFeeds() + 1).apply();
    }

    public int taskCharges() {
        return sp.getInt("taskCharges", 0);
    }

    public void addTaskCharge() {
        sp.edit().putInt("taskCharges", taskCharges() + 1).apply();
    }

    public boolean taskRewarded() {
        return sp.getBoolean("taskRewarded", false);
    }

    public void setTaskRewarded(boolean v) {
        sp.edit().putBoolean("taskRewarded", v).apply();
    }

    public boolean tasksDone() {
        return taskPets() >= 3 && taskFeeds() >= 1 && taskCharges() >= 1;
    }

    public String tasksText() {
        return "Задания: погладить " + Math.min(3, taskPets()) + "/3, покормить "
                + Math.min(1, taskFeeds()) + "/1, зарядка "
                + Math.min(1, taskCharges()) + "/1";
    }

    public long lastWeatherAt() {
        return sp.getLong("lastWeatherAt", 0);
    }

    public void setLastWeatherAt(long v) {
        sp.edit().putLong("lastWeatherAt", v).apply();
    }

    public String lastWeatherCat() {
        return sp.getString("lastWeatherCat", "");
    }

    public void setLastWeatherCat(String v) {
        sp.edit().putString("lastWeatherCat", v).apply();
    }

    public void logDiary(String field) {
        try {
            JSONObject root = new JSONObject(sp.getString("diary", "{}"));
            Calendar c = Calendar.getInstance();
            String key = String.format("%04d-%02d-%02d", c.get(Calendar.YEAR),
                    c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH));
            JSONObject day = root.optJSONObject(key);
            if (day == null) day = new JSONObject();
            day.put(field, day.optInt(field, 0) + 1);
            root.put(key, day);
            List<String> keys = new ArrayList<>();
            Iterator<String> it = root.keys();
            while (it.hasNext()) keys.add(it.next());
            Collections.sort(keys);
            while (keys.size() > 10) root.remove(keys.remove(0));
            sp.edit().putString("diary", root.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public String diaryText(int days) {
        try {
            JSONObject root = new JSONObject(sp.getString("diary", "{}"));
            List<String> keys = new ArrayList<>();
            Iterator<String> it = root.keys();
            while (it.hasNext()) keys.add(it.next());
            Collections.sort(keys);
            StringBuilder sb = new StringBuilder();
            int from = Math.max(0, keys.size() - days);
            for (int i = keys.size() - 1; i >= from; i--) {
                String key = keys.get(i);
                JSONObject d = root.optJSONObject(key);
                if (d == null) continue;
                String[] parts = key.split("-");
                String label = parts.length == 3 ? parts[2] + "." + parts[1] : key;
                sb.append(label)
                        .append(": глаж. ").append(d.optInt("pets", 0))
                        .append(", корм. ").append(d.optInt("feeds", 0))
                        .append(", тапов ").append(d.optInt("taps", 0))
                        .append(", зарядок ").append(d.optInt("charges", 0))
                        .append("\n");
            }
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }
}
