package io.github.bockets.rotationpilot;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;

final class State {
    static final String PREFS = "rotation";
    static final String MODE = "mode", LAST = "last", EXPERIMENT = "experimental", BOOT = "boot";
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static Mode mode(Context c) { return Mode.parse(prefs(c).getString(MODE, "SYSTEM")); }
    static boolean experimental(Context c) { return prefs(c).getBoolean(EXPERIMENT, false); }
    static boolean boot(Context c) { return prefs(c).getBoolean(BOOT, false); }
    static boolean available(Context c) { return experimental(c) ? LockScreenService.connected() : Settings.canDrawOverlays(c); }
    static boolean setMode(Context c, Mode mode) {
        if (mode != Mode.SYSTEM && !available(c)) return false;
        SharedPreferences.Editor edit = prefs(c).edit().putString(MODE, mode.name());
        if (mode != Mode.SYSTEM) edit.putString(LAST, mode.name());
        edit.apply();
        return reconcile(c);
    }
    static boolean reconcile(Context c) {
        Mode m = mode(c);
        if (experimental(c) || m == Mode.SYSTEM) {
            c.stopService(new Intent(c, RotationService.class));
            return true;
        }
        if (!Settings.canDrawOverlays(c)) { prefs(c).edit().putString(MODE, "SYSTEM").apply(); return false; }
        try {
            c.startForegroundService(new Intent(c, RotationService.class));
            return true;
        } catch (RuntimeException e) {
            prefs(c).edit().putString(MODE, "SYSTEM").apply();
            return false;
        }
    }
    static Mode last(Context c) {
        Mode m = Mode.parse(prefs(c).getString(LAST, "LANDSCAPE"));
        return m == Mode.SYSTEM ? Mode.LANDSCAPE : m;
    }
}
