package com.probot;

public class CombatMode {
    public enum Mode {
        OFF,
        CRYSTAL,
        SWORD,
        MACE
    }

    public static Mode CURRENT = Mode.OFF;

    public static void toggleCrystal() {
        CURRENT = (CURRENT == Mode.CRYSTAL) ? Mode.OFF : Mode.CRYSTAL;
    }

    public static void toggleSword() {
        CURRENT = (CURRENT == Mode.SWORD) ? Mode.OFF : Mode.SWORD;
    }

    public static void toggleMace() {
        CURRENT = (CURRENT == Mode.MACE) ? Mode.OFF : Mode.MACE;
    }
}
