package io.github.bockets.rotationpilot;

import android.content.Context;
import android.os.Binder;
import android.os.Parcel;
import android.os.RemoteException;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/** Shizuku user service. Only these fixed window-manager operations are exposed. */
public final class SystemRotationService extends Binder {
    static final String DESCRIPTOR = "io.github.bockets.rotationpilot.SystemRotation";
    static final int COMMAND = FIRST_CALL_TRANSACTION;
    private final int appUid;
    public SystemRotationService(Context context) throws Exception {
        appUid = context.getPackageManager().getApplicationInfo("io.github.bockets.rotationpilot", 0).uid;
    }
    @Override protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == 16777115) {
            if (Binder.getCallingUid() == appUid || Binder.getCallingUid() == 2000 || Binder.getCallingUid() == 0) {
                System.exit(0);
            }
            return true;
        }
        if (code != COMMAND) return super.onTransact(code, data, reply, flags);
        if (Binder.getCallingUid() != appUid) throw new SecurityException("Caller not authorized");
        data.enforceInterface(DESCRIPTOR);
        String result;
        try {
            String[] args = RotationCommands.arguments(data.readInt());
            Process p = new ProcessBuilder(args).redirectErrorStream(true).start();
            try {
                if (!p.waitFor(8, TimeUnit.SECONDS)) throw new IllegalStateException("Window manager timed out");
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                try (InputStream in = p.getInputStream()) {
                    byte[] buffer = new byte[512];
                    int n;
                    while ((n = in.read(buffer)) != -1) {
                        if (output.size() + n > 4096) throw new IllegalStateException("Unexpected command output");
                        output.write(buffer, 0, n);
                    }
                }
                String response = output.toString("UTF-8").trim();
                if (p.exitValue() != 0 || response.startsWith("Error") || response.startsWith("Exception"))
                    throw new IllegalStateException(response.isEmpty() ? "Window manager refused command" : response);
                result = "OK\n" + response;
            } finally { p.destroyForcibly(); }
        } catch (Exception e) { result = "ERROR\n" + e.getMessage(); }
        reply.writeNoException();
        reply.writeString(result);
        return true;
    }
}
