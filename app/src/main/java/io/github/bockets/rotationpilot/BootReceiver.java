package io.github.bockets.rotationpilot;
import android.content.*;
public final class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())) return;
        if (!State.boot(c)) State.prefs(c).edit().putString(State.MODE, "SYSTEM").apply();
        else if (!State.experimental(c)) State.reconcile(c);
    }
}
