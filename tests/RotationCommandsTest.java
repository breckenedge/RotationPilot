package io.github.bockets.rotationpilot;
import java.util.Arrays;
public class RotationCommandsTest {
    public static void main(String[] args) {
        for (int i=0;i<10;i++) if (!RotationCommands.arguments(i)[0].equals("/system/bin/wm")) throw new AssertionError();
        for (int i=0;i<4;i++) if (RotationCommands.userOp("lock "+i)!=3+i) throw new AssertionError();
        if (RotationCommands.userOp("free")!=2 || RotationCommands.fixedOp("default")!=7 ||
            RotationCommands.fixedOp("disabled")!=8 || RotationCommands.fixedOp("enabled")!=9) throw new AssertionError();
        try { RotationCommands.arguments(10); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
        try { RotationCommands.userOp("lock 9"); throw new AssertionError(); } catch (IllegalArgumentException expected) {}
        if (!Arrays.equals(RotationCommands.arguments(4),new String[]{"/system/bin/wm","user-rotation","lock","1"})) throw new AssertionError();
        System.out.println("Rotation shell allowlist and restore parsing tests passed");
    }
}
