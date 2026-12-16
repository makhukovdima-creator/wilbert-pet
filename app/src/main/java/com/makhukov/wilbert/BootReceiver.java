package com.makhukov.wilbert;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/**
 * Возвращает питомца после перезагрузки, если он был запущен.
 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent i) {
        if (i == null || !Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) return;
        PetPrefs p = new PetPrefs(c);
        if (p.running() && Settings.canDrawOverlays(c)) {
            try {
                Intent svc = new Intent(c, PetService.class).setAction(PetService.ACTION_START);
                c.startForegroundService(svc);
            } catch (Exception ignored) {
            }
        }
    }
}
