package io.github.bockets.rotationpilot;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

/** Only Android's two public rotation settings are written. No shell or hidden API. */
final class SystemRotation {
    private static final String ACCEL = "native_original_accel", ANGLE = "native_original_angle";
    private static final String LEGACY_USER = "system_original_user", LEGACY_FIXED = "system_original_fixed";
    static boolean saved(Context c) {
        SharedPreferences p = State.prefs(c);
        return p.contains(ACCEL) || p.contains(LEGACY_USER);
    }
    static boolean legacy(Context c) { return State.prefs(c).contains(LEGACY_USER); }
    static String priorFixed(Context c) {
        switch (State.prefs(c).getInt(LEGACY_FIXED,-1)) {
            case 7: return "default";
            case 8: return "disabled";
            case 9: return "enabled";
            default: return "default";
        }
    }
    static String readiness(Context c) {
        if (!Settings.System.canWrite(c)) return "Modify system settings permission required";
        try {
            ContentResolver r = c.getContentResolver();
            return "Settings access granted · angle " + RotationPolicy.degrees(readAngle(r)) +
                "° · " + (readAccel(r)==1 ? "auto-rotate on" : "auto-rotate off");
        } catch (Exception e) { return "Cannot read Android rotation settings"; }
    }
    private static int readAngle(ContentResolver r) throws Settings.SettingNotFoundException {
        int angle = Settings.System.getInt(r,Settings.System.USER_ROTATION);
        RotationPolicy.validateAngle(angle); return angle;
    }
    private static int readAccel(ContentResolver r) throws Settings.SettingNotFoundException {
        int accel = Settings.System.getInt(r,Settings.System.ACCELEROMETER_ROTATION);
        RotationPolicy.validateAccel(accel); return accel;
    }
    private static void write(ContentResolver r, String key, int v) {
        if (!Settings.System.putInt(r,key,v)) throw new IllegalStateException("Android rejected "+key);
    }
    private static void apply(ContentResolver r,int accel,int angle) throws Exception {
        RotationPolicy.validateAngle(angle); RotationPolicy.validateAccel(accel);
        if (accel == 0) {
            write(r,Settings.System.ACCELEROMETER_ROTATION,0);
            write(r,Settings.System.USER_ROTATION,angle);
        } else {
            write(r,Settings.System.USER_ROTATION,angle);
            write(r,Settings.System.ACCELEROMETER_ROTATION,1);
        }
        if (readAngle(r)!=angle || readAccel(r)!=accel)
            throw new IllegalStateException("Readback did not match the requested rotation settings");
    }
    static String run(Context c,int rotation) throws Exception {
        if (!Settings.System.canWrite(c)) throw new SecurityException("Grant Modify system settings first");
        SharedPreferences p = State.prefs(c);
        ContentResolver r = c.getContentResolver();
        if (legacy(c) && !p.contains(ACCEL)) {
            // Version 0.2.0 only stored the angle when auto-rotate was locked.
            int old = p.getInt(LEGACY_USER,-1);
            int accel = RotationPolicy.legacyAccel(old);
            int angle = RotationPolicy.legacyAngle(old,readAngle(r));
            if (!p.edit().putInt(ACCEL,accel).putInt(ANGLE,angle).commit())
                throw new IllegalStateException("Cannot preserve previous restore record");
        }
        if (rotation == -1) {
            if (!p.contains(ACCEL)) throw new IllegalStateException("No saved rotation settings");
            apply(r,p.getInt(ACCEL,-1),p.getInt(ANGLE,-1));
            String message = "Original angle and auto-rotate settings restored.";
            if (legacy(c)) {
                message += "\nThe earlier system policy must be restored separately with:\nadb shell wm fixed-to-user-rotation " + priorFixed(c);
            } else {
                message += "\nIf you enabled fixed rotation through ADB, restore its previous policy separately using the setup instructions.";
            }
            if (!p.edit().remove(ACCEL).remove(ANGLE).remove(LEGACY_USER).remove(LEGACY_FIXED).commit())
                throw new IllegalStateException("Settings restored, but restore record could not be cleared");
            return message;
        }
        RotationPolicy.validateAngle(rotation);
        if (!p.contains(ACCEL)) {
            int accel=readAccel(r), angle=readAngle(r);
            if (!p.edit().putInt(ACCEL,accel).putInt(ANGLE,angle).commit())
                throw new IllegalStateException("Could not save original settings");
        }
        try { apply(r,0,rotation); }
        catch (Exception e) {
            try { apply(r,p.getInt(ACCEL,-1),p.getInt(ANGLE,-1)); }
            catch (Exception rollback) { throw new IllegalStateException("Apply and rollback failed; saved settings retained: " + rollback.getMessage()); }
            throw new IllegalStateException("Apply failed; previous settings restored. " + e.getMessage());
        }
        return "Rotation settings verified. Lock and wake the phone to test. This does not verify the fixed display policy or Motorola lock-screen layout.";
    }
}
