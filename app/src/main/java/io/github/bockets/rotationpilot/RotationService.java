package io.github.bockets.rotationpilot;

import android.app.*;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.WindowManager;

public final class RotationService extends Service implements SharedPreferences.OnSharedPreferenceChangeListener {
    private OrientationOverlay overlay;
    private static volatile boolean active;
    static boolean active() { return active; }
    private static final String CHANNEL = "rotation_state";
    private static final String STOP = "io.github.bockets.rotationpilot.STOP";
    private final BroadcastReceiver wake = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { refresh(); }
    };
    @Override public void onCreate() {
        super.onCreate();
        overlay = new OrientationOverlay(this, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL, "Rotation control", NotificationManager.IMPORTANCE_LOW));
        State.prefs(this).registerOnSharedPreferenceChangeListener(this);
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(wake, f, Context.RECEIVER_NOT_EXPORTED);
        else registerReceiver(wake, f);
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) { State.setMode(this, Mode.SYSTEM); stopSelf(); return START_NOT_STICKY; }
        try { startForeground(1, notification()); }
        catch (RuntimeException e) {
            State.fail(this, "Android rejected the foreground service: " + e.getClass().getSimpleName());
            stopSelf();
            return START_NOT_STICKY;
        }
        refresh();
        return START_NOT_STICKY;
    }
    private Notification notification() {
        PendingIntent open = PendingIntent.getActivity(this, 1, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent stop = new Intent(this, RotationService.class).setAction(STOP);
        PendingIntent release = PendingIntent.getService(this, 2, stop, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CHANNEL).setSmallIcon(R.drawable.ic_pilot)
            .setContentTitle("RotationPilot").setContentText(State.mode(this).label + " requested")
            .setContentIntent(open).addAction(new Notification.Action.Builder(null, "Release", release).build())
            .setOngoing(true).setOnlyAlertOnce(true).build();
    }
    private void refresh() {
        Mode m = State.mode(this);
        if (m == Mode.SYSTEM || State.experimental(this)) { active = false; stopSelf(); return; }
        if (!Settings.canDrawOverlays(this) || !overlay.apply(m)) {
            State.fail(this, Settings.canDrawOverlays(this) ? "Android rejected the standard overlay: " + overlay.failure() : "Overlay permission is missing."); active = false; stopSelf(); return;
        }
        active = true;
        getSystemService(NotificationManager.class).notify(1, notification());
    }
    @Override public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (State.MODE.equals(key) || State.EXPERIMENT.equals(key)) refresh();
    }
    @Override public IBinder onBind(Intent i) { return null; }
    @Override public void onDestroy() {
        active = false;
        State.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        unregisterReceiver(wake);
        overlay.clear();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
