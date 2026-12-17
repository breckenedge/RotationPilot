package io.github.bockets.rotationpilot;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;

/** Optional experiment. Does not inspect events, windows, app names, or user input. */
public final class LockScreenService extends AccessibilityService implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static volatile boolean connected;
    private static volatile boolean active;
    static boolean active() { return active; }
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
        if (!State.experimental(this)) { overlay.clear(); active = false; return; }
        Mode mode = State.mode(this);
        boolean ok = overlay.apply(mode);
        active = ok && mode != Mode.SYSTEM;
        if (!ok) State.fail(this, "Android rejected the accessibility overlay: " + overlay.failure());
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* Intentionally ignored. */ }
    @Override public void onInterrupt() { /* No accessibility feedback to interrupt. */ }
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (State.MODE.equals(key) || State.EXPERIMENT.equals(key)) refresh();
    }
    @Override public void onDestroy() {
        connected = false;
        active = false;
        State.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        if (overlay != null) overlay.clear();
        if (State.experimental(this)) State.prefs(this).edit().putString(State.MODE, "SYSTEM").apply();
        super.onDestroy();
    }
}
