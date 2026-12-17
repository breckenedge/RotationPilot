package io.github.bockets.rotationpilot;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.os.Build;
public final class RotationTile extends TileService {
    @Override public void onStartListening() { super.onStartListening(); update(); }
    @Override public void onClick() {
        super.onClick();
        Runnable change = () -> { State.setMode(this, State.mode(this) == Mode.SYSTEM ? State.last(this) : Mode.SYSTEM); update(); };
        if (SystemRotation.saved(this)) return;
        if (isLocked()) unlockAndRun(change); else change.run();
    }
    private void update() {
        Tile t = getQsTile(); if (t == null) return;
        t.setState(SystemRotation.saved(this) ? Tile.STATE_UNAVAILABLE : !State.available(this) && State.mode(this) == Mode.SYSTEM ? Tile.STATE_UNAVAILABLE :
            State.mode(this) == Mode.SYSTEM ? Tile.STATE_INACTIVE : Tile.STATE_ACTIVE);
        if (Build.VERSION.SDK_INT >= 29) t.setSubtitle(SystemRotation.saved(this) ? "Native rotation active" : State.mode(this).label);
        t.updateTile();
    }
}
