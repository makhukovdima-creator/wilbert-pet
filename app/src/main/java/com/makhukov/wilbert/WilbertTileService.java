package com.makhukov.wilbert;

import android.content.Intent;
import android.graphics.drawable.Icon;
import android.provider.Settings;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/**
 * Плитка в шторке быстрых настроек: включить или спрятать Wilbert.
 */
public class WilbertTileService extends TileService {

    @Override
    public void onStartListening() {
        updateTile();
    }

    private void updateTile() {
        Tile t = getQsTile();
        if (t == null) return;
        boolean running = new PetPrefs(this).running();
        t.setState(running ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        t.setLabel("Wilbert");
        t.setIcon(Icon.createWithResource(this, R.drawable.ic_stat));
        t.updateTile();
    }

    @Override
    public void onClick() {
        PetPrefs prefs = new PetPrefs(this);
        if (prefs.running()) {
            startService(new Intent(this, PetService.class).setAction(PetService.ACTION_STOP));
        } else {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(this, MainActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivityAndCollapse(i);
                return;
            }
            startForegroundService(new Intent(this, PetService.class).setAction(PetService.ACTION_START));
        }
        updateTile();
    }
}
