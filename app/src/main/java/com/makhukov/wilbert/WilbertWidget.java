package com.makhukov.wilbert;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

/**
 * Виджет на домашнем экране: статус, задания и кнопка покормить.
 */
public class WilbertWidget extends AppWidgetProvider {

    public static final String ACTION_FEED = "com.makhukov.wilbert.widget.FEED";
    public static final String ACTION_PLAY = "com.makhukov.wilbert.widget.PLAY";
    public static final String ACTION_SLEEP = "com.makhukov.wilbert.widget.SLEEP";

    public static void update(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            ComponentName cn = new ComponentName(c, WilbertWidget.class);
            int[] ids = m.getAppWidgetIds(cn);
            for (int id : ids) {
                m.updateAppWidget(id, build(c));
            }
        } catch (Exception ignored) {
        }
    }

    private static RemoteViews build(Context c) {
        PetPrefs p = new PetPrefs(c);
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        String status = "Ур. " + p.level() + " · " + PetService.STAGE_NAMES[Math.min(4, p.stage() - 1)]
                + " · " + (p.hunger() >= 68f ? "голоден" : "сыт");
        v.setTextViewText(R.id.widget_status, status);
        v.setTextViewText(R.id.widget_tasks, p.tasksText());

        Intent feed = new Intent(c, WilbertWidget.class).setAction(ACTION_FEED);
        PendingIntent fi = PendingIntent.getBroadcast(c, 1, feed,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.widget_feed, fi);

        Intent open = new Intent(c, MainActivity.class);
        PendingIntent oi = PendingIntent.getActivity(c, 2, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.widget_open, oi);

        Intent play = new Intent(c, WilbertWidget.class).setAction(ACTION_PLAY);
        PendingIntent pi = PendingIntent.getBroadcast(c, 3, play,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.widget_play, pi);

        Intent sleep = new Intent(c, WilbertWidget.class).setAction(ACTION_SLEEP);
        PendingIntent si = PendingIntent.getBroadcast(c, 4, sleep,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        v.setOnClickPendingIntent(R.id.widget_sleep, si);
        v.setTextViewText(R.id.widget_sleep, p.asleep() ? "Разбудить" : "Сон");
        return v;
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int id : appWidgetIds) {
            appWidgetManager.updateAppWidget(id, build(context));
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (ACTION_FEED.equals(intent.getAction())) {
            Intent svc = new Intent(context, PetService.class).setAction(PetService.ACTION_FEED);
            context.startForegroundService(svc);
        } else if (ACTION_PLAY.equals(intent.getAction())) {
            Intent svc = new Intent(context, PetService.class).setAction(PetService.ACTION_PLAY);
            context.startForegroundService(svc);
        } else if (ACTION_SLEEP.equals(intent.getAction())) {
            Intent svc = new Intent(context, PetService.class).setAction(PetService.ACTION_SLEEP);
            context.startForegroundService(svc);
        }
    }
}
