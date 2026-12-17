package io.github.bockets.rotationpilot;

import android.content.Context;
import android.content.ComponentName;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.view.accessibility.AccessibilityManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;

final class State {
    static final String PREFS = "rotation";
    static final String MODE = "mode", LAST = "last", EXPERIMENT = "experimental", BOOT = "boot", ERROR = "last_error";
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    static Mode mode(Context c) { return Mode.parse(prefs(c).getString(MODE, "SYSTEM")); }
    static boolean experimental(Context c) { return prefs(c).getBoolean(EXPERIMENT, false); }
    static boolean boot(Context c) { return prefs(c).getBoolean(BOOT, false); }
    static boolean available(Context c) { return experimental(c) ? LockScreenService.connected() : Settings.canDrawOverlays(c); }
    static boolean accessibilityEnabled(Context c) {
        AccessibilityManager manager = c.getSystemService(AccessibilityManager.class);
        if (manager == null) return false;
        ComponentName ours = new ComponentName(c, LockScreenService.class);
        for (AccessibilityServiceInfo info : manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)) {
            if (info.getResolveInfo() == null || info.getResolveInfo().serviceInfo == null) continue;
            android.content.pm.ServiceInfo service = info.getResolveInfo().serviceInfo;
            if (ours.equals(new ComponentName(service.packageName, service.name))) return true;
        }
        return false;
    }
    static String readiness(Context c) {
        if (!experimental(c)) return Settings.canDrawOverlays(c) ? "Overlay permission granted" : "Display over other apps is OFF";
        if (LockScreenService.connected()) return "Accessibility service connected";
        return accessibilityEnabled(c) ? "Accessibility enabled — waiting for Android to connect the service" : "RotationPilot accessibility is OFF";
    }
    static String error(Context c) { return prefs(c).getString(ERROR, ""); }
    static void fail(Context c, String message) {
        prefs(c).edit().putString(ERROR, message).putString(MODE, "SYSTEM").apply();
    }
    static boolean setMode(Context c, Mode mode) {
        if (mode != Mode.SYSTEM && (SystemRotation.saved(c) || SystemRotation.busy() || !available(c))) return false;
        SharedPreferences.Editor edit = prefs(c).edit().remove(ERROR).putString(MODE, mode.name());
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
        if (!Settings.canDrawOverlays(c)) { fail(c, "Display over other apps permission is missing or was revoked."); return false; }
        try {
            c.startForegroundService(new Intent(c, RotationService.class));
            return true;
        } catch (RuntimeException e) {
            fail(c, "Android refused to start the rotation service: " + e.getClass().getSimpleName());
            return false;
        }
    }
    static Mode last(Context c) {
        Mode m = Mode.parse(prefs(c).getString(LAST, "LANDSCAPE"));
        return m == Mode.SYSTEM ? Mode.LANDSCAPE : m;
    }
}
