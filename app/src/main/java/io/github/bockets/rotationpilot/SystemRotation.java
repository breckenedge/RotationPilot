package io.github.bockets.rotationpilot;

import android.content.ComponentName;
import android.content.Context;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.content.pm.PackageManager;
import rikka.shizuku.Shizuku;

/** Saves original settings before writing and verifies all changes using the shell query. */
final class SystemRotation {
    private static final String USER = "system_original_user", FIXED = "system_original_fixed";
    private static boolean busy;
    interface Result { void done(String message); }
    static boolean saved(Context c) { return State.prefs(c).contains(USER); }
    static boolean busy() { return busy; }
    static String readiness() {
        try {
            if (!Shizuku.pingBinder()) return "Shizuku not running";
            if (Shizuku.getVersion() < 13) return "Shizuku too old";
            if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) return "Shizuku permission required";
            if (Shizuku.getUid() != 2000) return "ADB-shell Shizuku required (not root)";
            return "Shizuku ready";
        } catch (Exception e) { return "Shizuku unavailable"; }
    }
    static void run(Context context, int rotation, Result result) {
        if (busy) { result.done("A rotation operation is already running."); return; }
        if (!"Shizuku ready".equals(readiness())) { result.done(readiness()); return; }
        Context c = context.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(new ComponentName(c, SystemRotationService.class))
            .daemon(false).processNameSuffix("rotation_shell").version(3);
        busy = true;
        class Connection implements ServiceConnection {
            boolean started, finished;
            final Runnable timeout = () -> { if (!started) finish("Timed out connecting to Shizuku"); };
            void finish(String message) {
                if (finished) return;
                finished = true;
                main.removeCallbacks(timeout);
                try { Shizuku.unbindUserService(args, this, true); } catch (Exception ignored) {}
                busy = false;
                result.done(message);
            }
            @Override public void onServiceConnected(ComponentName name, IBinder binder) {
                if (finished || started) return;
                started = true;
                main.removeCallbacks(timeout);
                new Thread(() -> {
                    String message;
                    try { message = change(c, binder, rotation); }
                    catch (Exception e) { message = "System rotation: " + e.getMessage() + (saved(c) ? ". Restore remains available." : ""); }
                    String finalMessage = message;
                    main.post(() -> finish(finalMessage));
                }, "rotation-system-operation").start();
            }
            @Override public void onServiceDisconnected(ComponentName name) {
                if (!started) finish("Shizuku disconnected");
            }
        }
        Connection connection = new Connection();
        try {
            main.postDelayed(connection.timeout, 15000);
            Shizuku.bindUserService(args, connection);
        } catch (Exception e) {
            connection.finish("Unable to connect: " + e.getMessage());
        }
    }
    private static String call(IBinder binder, int op) throws Exception {
        Parcel data = Parcel.obtain(), reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(SystemRotationService.DESCRIPTOR);
            data.writeInt(op);
            if (!binder.transact(SystemRotationService.COMMAND,data,reply,0)) throw new IllegalStateException("Service refused request");
            reply.readException();
            String r = reply.readString();
            if (r == null || !r.startsWith("OK\n")) throw new IllegalStateException(r == null ? "No response" : r.replace("ERROR\n",""));
            return r.substring(3);
        } finally { data.recycle(); reply.recycle(); }
    }
    private static void restore(SharedPreferences p, IBinder b) throws Exception {
        int user = p.getInt(USER,-1), fixed = p.getInt(FIXED,-1);
        if (user < 2 || user > 6 || fixed < 7 || fixed > 9) throw new IllegalStateException("No valid saved rotation state");
        call(b,fixed); call(b,user);
        if (RotationCommands.userOp(call(b,0)) != user || RotationCommands.fixedOp(call(b,1)) != fixed)
            throw new IllegalStateException("Restore verification failed");
        if (!p.edit().remove(USER).remove(FIXED).commit()) throw new IllegalStateException("Unable to clear restore record");
    }
    private static String change(Context c, IBinder b, int rotation) throws Exception {
        SharedPreferences p = State.prefs(c);
        if (rotation == -1) { restore(p,b); return "Original system rotation restored and verified."; }
        if (rotation != 1 && rotation != 3) throw new IllegalArgumentException("Only landscape supported");
        if (!saved(c)) {
            int user = RotationCommands.userOp(call(b,0)), fixed = RotationCommands.fixedOp(call(b,1));
            if (!p.edit().putInt(USER,user).putInt(FIXED,fixed).commit()) throw new IllegalStateException("Could not save original settings");
        }
        try {
            call(b,rotation+3); call(b,9);
            if (RotationCommands.userOp(call(b,0)) != rotation+3 || RotationCommands.fixedOp(call(b,1)) != 9)
                throw new IllegalStateException("System rotation verification failed");
            return "System landscape verified. Lock and wake the phone to test the secure screen.";
        } catch (Exception failure) {
            try { restore(p,b); } catch (Exception restoreFailure) {
                throw new IllegalStateException("Apply failed; restore also failed: " + restoreFailure.getMessage());
            }
            throw new IllegalStateException("Apply failed; original settings restored: " + failure.getMessage());
        }
    }
}
