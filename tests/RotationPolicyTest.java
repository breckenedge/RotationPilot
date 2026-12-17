package io.github.bockets.rotationpilot;
public final class RotationPolicyTest {
    public static void main(String[] args) {
        for(int i=0;i<4;i++) {
            if (RotationPolicy.degrees(i)!=i*90 || RotationPolicy.legacyAngle(i+3,0)!=i || RotationPolicy.legacyAccel(i+3)!=0) throw new AssertionError();
        }
        if(RotationPolicy.legacyAccel(2)!=1 || RotationPolicy.legacyAngle(2,3)!=3) throw new AssertionError();
        try { RotationPolicy.validateAngle(4); throw new AssertionError(); } catch(IllegalArgumentException expected){}
        try { RotationPolicy.validateAccel(2); throw new AssertionError(); } catch(IllegalArgumentException expected){}
        System.out.println("Native rotation and upgrade restore parsing tests passed");
    }
}
