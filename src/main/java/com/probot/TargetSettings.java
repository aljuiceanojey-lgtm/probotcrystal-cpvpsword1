package com.probot;

public class TargetSettings {
    public enum TotemDelay {
        MS_1("1ms", 1),
        SEC_1("1s", 20),
        SEC_2("2s", 40);

        public final String label;
        public final int ticks;

        TotemDelay(String label, int ticks) {
            this.label = label;
            this.ticks = ticks;
        }
    }

    public static boolean swordNearestOnly = true;
    public static boolean swordPlayers = true;
    public static boolean swordMobs = false;
    public static boolean autoWeb = true;
    public static boolean swordEscapeGap = true;

    public static boolean crystalPlayers = true;
    public static boolean crystalMobs = false;
    public static boolean autoPearl = true;
    public static boolean autoObsidian = true;
    public static boolean autoAnchor = true;

    public static boolean macePlayers = true;
    public static boolean maceMobs = false;

    public static boolean autoTotem = true;
    public static TotemDelay totemDelay = TotemDelay.MS_1;
}
