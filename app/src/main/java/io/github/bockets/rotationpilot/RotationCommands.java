package io.github.bockets.rotationpilot;

/** Fixed allowlist; no caller-provided command strings or shell interpretation. */
final class RotationCommands {
    static String[] arguments(int op) {
        switch (op) {
            case 0: return new String[]{"/system/bin/wm","user-rotation"};
            case 1: return new String[]{"/system/bin/wm","fixed-to-user-rotation"};
            case 2: return new String[]{"/system/bin/wm","user-rotation","free"};
            case 3: case 4: case 5: case 6:
                return new String[]{"/system/bin/wm","user-rotation","lock",Integer.toString(op-3)};
            case 7: return new String[]{"/system/bin/wm","fixed-to-user-rotation","default"};
            case 8: return new String[]{"/system/bin/wm","fixed-to-user-rotation","disabled"};
            case 9: return new String[]{"/system/bin/wm","fixed-to-user-rotation","enabled"};
            default: throw new IllegalArgumentException("Unknown rotation command");
        }
    }
    static int userOp(String s) {
        if ("free".equals(s)) return 2;
        if (s.matches("lock [0-3]")) return 3 + s.charAt(5)-'0';
        throw new IllegalArgumentException("Unsupported user rotation response: " + s);
    }
    static int fixedOp(String s) {
        switch (s) {
            case "default": return 7;
            case "disabled": return 8;
            case "enabled": return 9;
            default: throw new IllegalArgumentException("Unsupported fixed rotation response: " + s);
        }
    }
}
