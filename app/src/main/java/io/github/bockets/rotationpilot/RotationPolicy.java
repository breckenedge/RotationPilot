package io.github.bockets.rotationpilot;
final class RotationPolicy {
    static void validateAngle(int v) { if (v<0 || v>3) throw new IllegalArgumentException("Invalid rotation angle"); }
    static void validateAccel(int v) { if (v!=0 && v!=1) throw new IllegalArgumentException("Invalid auto-rotate value"); }
    static int degrees(int v) { validateAngle(v); return v*90; }
    static int legacyAccel(int v) {
        if (v<2 || v>6) throw new IllegalArgumentException("Invalid old restore record");
        return v==2?1:0;
    }
    static int legacyAngle(int v,int current) {
        legacyAccel(v); validateAngle(current); return v==2?current:v-3;
    }
}
