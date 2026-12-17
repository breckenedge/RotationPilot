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
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff101A22, PANEL=0xff1C2A33, GREEN=0xff78DCC1, TEXT=0xffE8F3F1, MUTED=0xffACC1C4;
    private LinearLayout body;
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    @Override public void onCreate(Bundle b) { super.onCreate(b); }
    @Override public void onResume() { super.onResume(); render(); }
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
        if (!State.setMode(this,mode)) toast("Enable the selected rotation mechanism first.");
        render();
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
        TextView status=text(selected==Mode.SYSTEM?"System controls rotation":selected.label+" requested",20,GREEN,true);
        status.setPadding(dp(16),dp(17),dp(16),dp(17)); status.setBackground(bg(PANEL,0xff354C55)); add(status,20);
        add(text("Rotation mode",18,TEXT,true),22);
        for (Mode m:Mode.values()) add(button(m.label, m==selected,()->choose(m)),8);
        add(text("Rotation mechanism",18,TEXT,true),24);
        boolean exp=State.experimental(this);
        add(button("Standard overlay",!exp,()->switchBackend(false)),8);
        add(button("Experimental accessibility overlay",exp,()->new AlertDialog.Builder(this)
            .setTitle("Experimental lock screen rotation")
            .setMessage("This uses an accessibility overlay without reading window content, gestures, screenshots or keys. It might still fail on the secure Motorola lock screen. You can disable it at any time in Accessibility settings.")
            .setNegativeButton("Cancel",null).setPositiveButton("Select",(d,w)->switchBackend(true)).show()),8);
        if (exp) {
            add(text(LockScreenService.connected()?"Accessibility service connected":"Accessibility service not connected",14,MUTED,false),10);
            add(button("Open Accessibility settings",false,()->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))),8);
        } else {
            add(text(Settings.canDrawOverlays(this)?"Display overlay permission granted":"Display overlay permission required",14,MUTED,false),10);
            add(button("Manage display overlay permission",false,()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())))),8);
        }
        Switch boot=new Switch(this); boot.setText("Restore on restart"); boot.setTextColor(TEXT); boot.setChecked(State.boot(this));
        boot.setOnCheckedChangeListener((b,on)->State.prefs(this).edit().putBoolean(State.BOOT,on).apply()); add(boot,20);
        if (Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            add(button("Enable service notification",false,()->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10)),10);
        add(text("Quick Settings",18,TEXT,true),24);
        add(text("Edit your Quick Settings tiles and add RotationPilot. Tap to release or reapply the last mode.",14,MUTED,false),6);
        add(text("No network access. No analytics. No backup. A requested orientation may be refused by firmware.",13,MUTED,false),22);
        setContentView(scroll);
    }
    private void switchBackend(boolean experimental) {
        State.setMode(this,Mode.SYSTEM);
        State.prefs(this).edit().putBoolean(State.EXPERIMENT,experimental).apply();
        render();
    }
}
