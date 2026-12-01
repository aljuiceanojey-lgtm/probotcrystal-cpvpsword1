package com.probot;

public final class CombatMode {
    public enum Mode {
        OFF,
        CRYSTAL,
        SWORD
    }

    private static Mode current = Mode.OFF;

    public static Mode get() {
        return current;
    }

    public static void toggleCrystal() {
        current = current == Mode.CRYSTAL ? Mode.OFF : Mode.CRYSTAL;
    }

    public static void toggleSword() {
        current = current == Mode.SWORD ? Mode.OFF : Mode.SWORD;
    }

    private CombatMode() {}
}
