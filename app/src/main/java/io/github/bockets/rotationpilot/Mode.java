package io.github.bockets.rotationpilot;
import android.content.pm.ActivityInfo;

enum Mode {
    SYSTEM("System default", ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED),
    PORTRAIT("Portrait", ActivityInfo.SCREEN_ORIENTATION_PORTRAIT),
    LANDSCAPE("Landscape", ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE),
    REVERSE_PORTRAIT("Reverse portrait", ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT),
    REVERSE_LANDSCAPE("Reverse landscape", ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE),
    SENSOR_LANDSCAPE("Sensor landscape", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),
    SENSOR("All directions", ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);

    final String label;
    final int orientation;
    Mode(String label, int orientation) { this.label = label; this.orientation = orientation; }
    static Mode parse(String value) {
        try { return valueOf(value); } catch (IllegalArgumentException | NullPointerException e) { return SYSTEM; }
    }
}
