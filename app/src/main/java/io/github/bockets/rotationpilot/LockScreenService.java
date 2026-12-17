package io.github.bockets.rotationpilot;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/** Optional experiment. Does not inspect events, windows, app names, or user input. */
public final class LockScreenService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static volatile boolean connected;
    private OrientationOverlay overlay;
    static boolean connected() { return connected; }
    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        connected = true;
        overlay = new OrientationOverlay(this, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY);
        State.prefs(this).registerOnSharedPreferenceChangeListener(this);
        refresh();
    }
    private void refresh() {
        if (overlay == null) return;
        if (!State.experimental(this)) { overlay.clear(); return; }
        if (!overlay.apply(State.mode(this))) State.prefs(this).edit().putString(State.MODE, "SYSTEM").apply();
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* Intentionally ignored. */ }
    @Override public void onInterrupt() { if (overlay != null) overlay.clear(); }
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (State.MODE.equals(key) || State.EXPERIMENT.equals(key)) refresh();
    }
    @Override public void onDestroy() {
        connected = false;
        State.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        if (overlay != null) overlay.clear();
        if (State.experimental(this)) State.prefs(this).edit().putString(State.MODE, "SYSTEM").apply();
        super.onDestroy();
    }
}
