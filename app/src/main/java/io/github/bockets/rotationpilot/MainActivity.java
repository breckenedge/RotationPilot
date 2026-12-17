package io.github.bockets.rotationpilot;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.content.ActivityNotFoundException;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff101A22, PANEL=0xff1C2A33, GREEN=0xff78DCC1, TEXT=0xffE8F3F1, MUTED=0xffACC1C4;
    private LinearLayout body;
    private TextView status, readiness, errorStatus, systemStatus;
    private final rikka.shizuku.Shizuku.OnRequestPermissionResultListener permissionListener = (code, grant) -> {
        if (code == 101 && grant == PackageManager.PERMISSION_GRANTED) toast("Shizuku authorized. Choose system landscape.");
        updateStatus();
    };
    private Mode pending = Mode.SYSTEM;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (pending != Mode.SYSTEM && State.available(MainActivity.this)) {
                Mode requested = pending;
                pending = Mode.SYSTEM;
                State.setMode(MainActivity.this, requested);
                render();
            }
            updateStatus();
            handler.postDelayed(this, 500);
        }
    };
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        rikka.shizuku.Shizuku.addRequestPermissionResultListener(permissionListener);
        if (b != null) pending = Mode.parse(b.getString("pending"));
    }
    @Override protected void onDestroy() {
        rikka.shizuku.Shizuku.removeRequestPermissionResultListener(permissionListener);
        super.onDestroy();
    }
    @Override public void onSaveInstanceState(Bundle b) {
        b.putString("pending", pending.name());
        super.onSaveInstanceState(b);
    }
    @Override public void onResume() {
        super.onResume();
        render();
        handler.removeCallbacks(poll);
        handler.post(poll);
    }
    @Override public void onPause() {
        handler.removeCallbacks(poll);
        super.onPause();
    }
    private TextView text(String str, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(str); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    private GradientDrawable bg(int color, int stroke) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(14));
        if (stroke != 0) d.setStroke(dp(1),stroke); return d;
    }
    private void add(View v, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(top); body.addView(v,p);
    }
    private Button button(String label, boolean active, Runnable click) {
        Button b=new Button(this); b.setText(label); b.setTextSize(15); b.setAllCaps(false);
        b.setTextColor(active?BG:TEXT); b.setBackground(bg(active?GREEN:PANEL,active?GREEN:0xff354C55));
        b.setMinHeight(dp(48)); b.setPadding(dp(12),dp(10),dp(12),dp(10));
        b.setOnClickListener(v->click.run()); return b;
    }
    private void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }
    private void choose(Mode mode) {
        if (SystemRotation.saved(this) || SystemRotation.busy()) {
            toast("Restore system-level rotation before switching overlay modes.");
            return;
        }
        if (mode == Mode.SYSTEM) {
            pending = Mode.SYSTEM;
            State.setMode(this, mode);
            render(); return;
        }
        if (State.available(this)) {
            pending = Mode.SYSTEM;
            if (!State.setMode(this, mode)) toast(State.error(this));
            render(); return;
        }
        pending = mode;
        render();
        boolean exp = State.experimental(this);
        if (exp && State.accessibilityEnabled(this)) {
            toast("Waiting for Android to connect the accessibility service. If it stays disconnected, toggle the service off and on in Settings.");
            return;
        }
        new AlertDialog.Builder(this)
            .setTitle(exp ? "Enable RotationPilot accessibility" : "Allow display over other apps")
            .setMessage(exp
                ? "In Android Accessibility settings, find RotationPilot and enable its service. If Android blocks it as a restricted setting, review the App info screen. Only enable it if you trust this APK."
                : "Android opens a list of apps. Select RotationPilot and turn on Allow display over other apps. Return here to apply " + mode.label + ".")
            .setNegativeButton("Cancel", (d,w)->{ pending=Mode.SYSTEM; updateStatus(); })
            .setPositiveButton("Open Android settings", (d,w)->openPermission())
            .setOnCancelListener(d->{pending=Mode.SYSTEM; updateStatus();}).show();
    }
    private void openPermission() {
        Intent intent = State.experimental(this) ? new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            : new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()));
        try { startActivity(intent); } catch (ActivityNotFoundException e) { openAppInfo(); }
    }
    private void openAppInfo() {
        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:"+getPackageName()))); }
        catch (ActivityNotFoundException e) { toast("Android App info could not be opened."); }
    }
    private void updateStatus() {
        if (status == null || readiness == null || errorStatus == null) return;
        Mode m = State.mode(this);
        boolean active = State.experimental(this) ? LockScreenService.active() : RotationService.active();
        status.setText(pending != Mode.SYSTEM ? "Waiting to apply " + pending.label :
            m == Mode.SYSTEM ? "System controls rotation" : active ? m.label + " · overlay attached" : m.label + " · starting");
        if (SystemRotation.saved(this)) status.setText("System-level rotation · restore record saved");
        if (systemStatus != null) systemStatus.setText(SystemRotation.readiness() +
            (SystemRotation.busy() ? " · working" : SystemRotation.saved(this) ? " · restore available" : ""));
        readiness.setText(State.readiness(this));
        errorStatus.setText(State.error(this));
        errorStatus.setVisibility(State.error(this).isEmpty() ? View.GONE : View.VISIBLE);
    }
    private void render() {
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(dp(22),dp(20),dp(22),dp(32));
        if (Build.VERSION.SDK_INT >= 35) body.setOnApplyWindowInsetsListener((v,insets)->{
            android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars());
            v.setPadding(dp(22)+i.left,dp(20)+i.top,dp(22)+i.right,dp(32)+i.bottom); return insets;
        });
        scroll.addView(body);
        add(text("RotationPilot",32,TEXT,true),0);
        add(text("Orientation control · offline",15,MUTED,false),4);
        Mode selected=State.mode(this);
        status=text("",20,GREEN,true);
        status.setPadding(dp(16),dp(17),dp(16),dp(17)); status.setBackground(bg(PANEL,0xff354C55)); add(status,20);
        readiness=text("",15,MUTED,true); add(readiness,10);
        errorStatus=text("",14,0xffFFB5A5,false); add(errorStatus,8);
        add(button(State.experimental(this)?"Open Accessibility settings":"Open overlay permission settings",false,this::openPermission),8);
        if (State.experimental(this)) {
            add(button("Open App info (if Android blocks accessibility)",false,this::openAppInfo),8);
        }
        add(text("Rotation mode",18,TEXT,true),22);
        for (Mode m:Mode.values()) add(button(m.label, m==selected,()->choose(m)),8);
        add(text("Rotation mechanism",18,TEXT,true),24);
        boolean exp=State.experimental(this);
        add(button("Standard overlay",!exp,()->switchBackend(false)),8);
        add(button("Experimental accessibility overlay",exp,()->new AlertDialog.Builder(this)
            .setTitle("Experimental lock screen rotation")
            .setMessage("This uses an accessibility overlay without reading window content, gestures, screenshots or keys. It might still fail on the secure Motorola lock screen. You can disable it at any time in Accessibility settings.")
            .setNegativeButton("Cancel",null).setPositiveButton("Select",(d,w)->switchBackend(true)).show()),8);

        add(text("System-level rotation (experimental)",18,TEXT,true),24);
        add(text("For secure lock screens that ignore overlays. Requires the open-source Shizuku app running in ADB-shell mode. Affects the whole display, can persist after reboot, and does not change your PIN or lock security. Restore before uninstalling.",14,MUTED,false),6);
        systemStatus=text("",15,GREEN,true); add(systemStatus,8);
        add(button("Authorize Shizuku",false,this::authorizeShizuku),8);
        add(button("System landscape",false,()->confirmSystem(1)),8);
        add(button("System reverse landscape",false,()->confirmSystem(3)),8);
        add(button("Restore original system rotation",false,()->runSystem(-1)),8);

        Switch boot=new Switch(this); boot.setText("Restore on restart"); boot.setTextColor(TEXT); boot.setChecked(State.boot(this));
        boot.setOnCheckedChangeListener((b,on)->State.prefs(this).edit().putBoolean(State.BOOT,on).apply()); add(boot,20);
        if (Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            add(button("Enable service notification",false,()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10)),10);
        add(text("Quick Settings",18,TEXT,true),24);
        add(text("Edit your Quick Settings tiles and add RotationPilot. Tap to release or reapply the last mode.",14,MUTED,false),6);
        add(text("No network access. No analytics. No backup. A requested orientation may be refused by firmware.",13,MUTED,false),22);
        setContentView(scroll);
        updateStatus();
    }
    private void authorizeShizuku() {
        try {
            if (!rikka.shizuku.Shizuku.pingBinder()) {
                new AlertDialog.Builder(this).setTitle("Start Shizuku first")
                    .setMessage("Install Shizuku from its official GitHub releases. On Android 11+, start it using Wireless debugging. Then return here and authorize RotationPilot.")
                    .setPositiveButton("OK",null).show(); return;
            }
            if (rikka.shizuku.Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) toast(SystemRotation.readiness());
            else rikka.shizuku.Shizuku.requestPermission(101);
        } catch (Exception e) { toast("Shizuku unavailable: " + e.getMessage()); }
    }
    private void confirmSystem(int rotation) {
        if (!"Shizuku ready".equals(SystemRotation.readiness())) { authorizeShizuku(); return; }
        new AlertDialog.Builder(this).setTitle("Force system landscape?")
            .setMessage("This changes Android's display rotation policy, including apps that request portrait. The original settings are saved. The change may persist after reboot. Motorola lock-screen behavior still needs testing.")
            .setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->runSystem(rotation)).show();
    }
    private void runSystem(int rotation) {
        if (rotation == -1 && !SystemRotation.saved(this)) { toast("No saved system rotation settings."); return; }
        if (SystemRotation.busy()) { toast("Wait for the current rotation operation."); return; }
        pending = Mode.SYSTEM;
        State.setMode(this, Mode.SYSTEM);
        SystemRotation.run(this,rotation,message->{
            if (!isFinishing() && !isDestroyed()) {
                render();
                new AlertDialog.Builder(this).setTitle("System rotation result").setMessage(message).setPositiveButton("OK",null).show();
            }
        });
        updateStatus();
    }
    private void switchBackend(boolean experimental) {
        if (SystemRotation.saved(this) || SystemRotation.busy()) { toast("Restore system rotation first."); return; }
        pending = Mode.SYSTEM;
        State.setMode(this,Mode.SYSTEM);
        State.prefs(this).edit().putBoolean(State.EXPERIMENT,experimental).apply();
        render();
    }
}
