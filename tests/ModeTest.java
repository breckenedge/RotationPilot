package io.github.bockets.rotationpilot;
public final class ModeTest {
    public static void main(String[] args) {
        if (Mode.parse(null) != Mode.SYSTEM || Mode.parse("bad") != Mode.SYSTEM) throw new AssertionError("Fallback");
        for (Mode m : Mode.values()) if (Mode.parse(m.name()) != m) throw new AssertionError("Round trip");
        if (Mode.LANDSCAPE.orientation != 0 || Mode.REVERSE_LANDSCAPE.orientation != 8 ||
            Mode.SENSOR_LANDSCAPE.orientation != 6 || Mode.SYSTEM.orientation != -1) throw new AssertionError("Orientation mapping");
        System.out.println("Mode mapping tests passed");
    }
}
