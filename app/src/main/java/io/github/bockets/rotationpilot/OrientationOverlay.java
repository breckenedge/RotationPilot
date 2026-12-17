package io.github.bockets.rotationpilot;

import android.content.Context;
import android.graphics.PixelFormat;
import android.view.View;
import android.view.WindowManager;

/** A one-pixel transparent window with no touch, focus or input access. */
final class OrientationOverlay {
    private final Context context;
    private final WindowManager manager;
    private final int type;
    private View view;
    private String failure = "";
    String failure() { return failure; }
    OrientationOverlay(Context context, int type) {
        this.context = context; this.type = type;
        manager = context.getSystemService(WindowManager.class);
    }
    boolean apply(Mode mode) {
        failure = "";
        if (mode == Mode.SYSTEM) { clear(); return true; }
        if (manager == null) { failure = "Window manager unavailable"; return false; }
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(1, 1, type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, PixelFormat.TRANSLUCENT);
        params.alpha = 0.1f;
        params.screenOrientation = mode.orientation;
        try {
            if (view == null) {
                View next = new View(context);
                manager.addView(next, params);
                view = next;
            } else manager.updateViewLayout(view, params);
            return true;
        } catch (RuntimeException e) { failure = e.getClass().getSimpleName(); clear(); return false; }
    }
    void clear() {
        if (view != null) {
            try { manager.removeViewImmediate(view); } catch (RuntimeException ignored) { }
            view = null;
        }
    }
}
