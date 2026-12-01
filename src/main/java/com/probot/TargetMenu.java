package com.probot;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TargetMenu extends Screen {
    private enum Page {
        MAIN,
        SWORD_SETTINGS,
        CRYSTAL_SETTINGS,
        MACE_SETTINGS,
        TOTEM_SETTINGS
    }

    private Page currentPage = Page.MAIN;

    public TargetMenu() {
        super(Component.literal("ProBot Client GUI"));
    }

    @Override
    protected void init() {
        this.clearWidgets();
        int cx = this.width / 2;
        int top = this.height / 2 - 92;

        addTopCategoryTabs(cx, top);

        if (currentPage == Page.MAIN) {
            initMainPage(cx, top + 30);
        } else if (currentPage == Page.SWORD_SETTINGS) {
            initSwordPage(cx, top + 30);
        } else if (currentPage == Page.CRYSTAL_SETTINGS) {
            initCrystalPage(cx, top + 30);
        } else if (currentPage == Page.MACE_SETTINGS) {
            initMacePage(cx, top + 30);
        } else if (currentPage == Page.TOTEM_SETTINGS) {
            initTotemPage(cx, top + 30);
        }
    }

    private void addTopCategoryTabs(int cx, int y) {
        this.addRenderableWidget(Button.builder(Component.literal(tabLabel("MODULES", currentPage == Page.MAIN)), btn -> {
            currentPage = Page.MAIN;
            this.init();
        }).bounds(cx - 145, y, 60, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal(tabLabel("CPVP", currentPage == Page.SWORD_SETTINGS)), btn -> {
            currentPage = Page.SWORD_SETTINGS;
            this.init();
        }).bounds(cx - 82, y, 54, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal(tabLabel("CRYSTAL", currentPage == Page.CRYSTAL_SETTINGS)), btn -> {
            currentPage = Page.CRYSTAL_SETTINGS;
            this.init();
        }).bounds(cx - 25, y, 62, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal(tabLabel("MACE", currentPage == Page.MACE_SETTINGS)), btn -> {
            currentPage = Page.MACE_SETTINGS;
            this.init();
        }).bounds(cx + 40, y, 50, 18).build());

        this.addRenderableWidget(Button.builder(Component.literal(tabLabel("TOTEM", currentPage == Page.TOTEM_SETTINGS)), btn -> {
            currentPage = Page.TOTEM_SETTINGS;
            this.init();
        }).bounds(cx + 93, y, 52, 18).build());
    }

    private String tabLabel(String name, boolean selected) {
        return selected ? "§b§l" + name : "§7" + name;
    }

    private void initMainPage(int cx, int startY) {
        boolean swordActive = CombatMode.CURRENT == CombatMode.Mode.SWORD;
        boolean crystalActive = CombatMode.CURRENT == CombatMode.Mode.CRYSTAL;
        boolean maceActive = CombatMode.CURRENT == CombatMode.Mode.MACE;

        this.addRenderableWidget(Button.builder(
                Component.literal(moduleText("Auto CPVP Sword", swordActive)),
                btn -> {
                    CombatMode.toggleSword();
                    this.init();
                }
        ).bounds(cx - 135, startY, 210, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§bCFG"),
                btn -> {
                    currentPage = Page.SWORD_SETTINGS;
                    this.init();
                }
        ).bounds(cx + 80, startY, 55, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(moduleText("Auto Crystal PvP", crystalActive)),
                btn -> {
                    CombatMode.toggleCrystal();
                    this.init();
                }
        ).bounds(cx - 135, startY + 28, 210, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§bCFG"),
                btn -> {
                    currentPage = Page.CRYSTAL_SETTINGS;
                    this.init();
                }
        ).bounds(cx + 80, startY + 28, 55, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(moduleText("Auto Elytra Mace", maceActive)),
                btn -> {
                    CombatMode.toggleMace();
                    this.init();
                }
        ).bounds(cx - 135, startY + 56, 210, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§bCFG"),
                btn -> {
                    currentPage = Page.MACE_SETTINGS;
                    this.init();
                }
        ).bounds(cx + 80, startY + 56, 55, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(moduleText("Auto Totem (" + TargetSettings.totemDelay.label + ")", TargetSettings.autoTotem)),
                btn -> {
                    TargetSettings.autoTotem = !TargetSettings.autoTotem;
                    this.init();
                }
        ).bounds(cx - 135, startY + 84, 210, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§bCFG"),
                btn -> {
                    currentPage = Page.TOTEM_SETTINGS;
                    this.init();
                }
        ).bounds(cx + 80, startY + 84, 55, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§cDisable Combat Bot"),
                btn -> {
                    CombatMode.CURRENT = CombatMode.Mode.OFF;
                    this.init();
                }
        ).bounds(cx - 135, startY + 116, 130, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§fClose [ESC]"),
                btn -> this.onClose()
        ).bounds(cx + 5, startY + 116, 130, 20).build());
    }

    private void initSwordPage(int cx, int startY) {
        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Target Nearest Only", TargetSettings.swordNearestOnly)),
                btn -> {
                    TargetSettings.swordNearestOnly = !TargetSettings.swordNearestOnly;
                    this.init();
                }
        ).bounds(cx - 135, startY, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Target Players", TargetSettings.swordPlayers)),
                btn -> {
                    TargetSettings.swordPlayers = !TargetSettings.swordPlayers;
                    this.init();
                }
        ).bounds(cx - 135, startY + 24, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Target Mobs", TargetSettings.swordMobs)),
                btn -> {
                    TargetSettings.swordMobs = !TargetSettings.swordMobs;
                    this.init();
                }
        ).bounds(cx - 135, startY + 48, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Auto Web (1 Web Only)", TargetSettings.autoWeb)),
                btn -> {
                    TargetSettings.autoWeb = !TargetSettings.autoWeb;
                    this.init();
                }
        ).bounds(cx - 135, startY + 72, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Low HP Web + Run + Gap", TargetSettings.swordEscapeGap)),
                btn -> {
                    TargetSettings.swordEscapeGap = !TargetSettings.swordEscapeGap;
                    this.init();
                }
        ).bounds(cx - 135, startY + 96, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§b< Back to Modules"),
                btn -> {
                    currentPage = Page.MAIN;
                    this.init();
                }
        ).bounds(cx - 135, startY + 122, 270, 20).build());
    }

    private void initCrystalPage(int cx, int startY) {
        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Target Players", TargetSettings.crystalPlayers)),
                btn -> {
                    TargetSettings.crystalPlayers = !TargetSettings.crystalPlayers;
                    this.init();
                }
        ).bounds(cx - 135, startY, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Target Mobs", TargetSettings.crystalMobs)),
                btn -> {
                    TargetSettings.crystalMobs = !TargetSettings.crystalMobs;
                    this.init();
                }
        ).bounds(cx - 135, startY + 24, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Safe Path Auto Pearl", TargetSettings.autoPearl)),
                btn -> {
                    TargetSettings.autoPearl = !TargetSettings.autoPearl;
                    this.init();
                }
        ).bounds(cx - 135, startY + 48, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Smart Auto Obsidian", TargetSettings.autoObsidian)),
                btn -> {
                    TargetSettings.autoObsidian = !TargetSettings.autoObsidian;
                    this.init();
                }
        ).bounds(cx - 135, startY + 72, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Safe Hole Auto Anchor", TargetSettings.autoAnchor)),
                btn -> {
                    TargetSettings.autoAnchor = !TargetSettings.autoAnchor;
                    this.init();
                }
        ).bounds(cx - 135, startY + 96, 270, 20).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§b< Back to Modules"),
                btn -> {
                    currentPage = Page.MAIN;
                    this.init();
                }
        ).bounds(cx - 135, startY + 122, 270, 20).build());
    }

    private void initMacePage(int cx, int startY) {
        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Mace Target Players", TargetSettings.macePlayers)),
                btn -> {
                    TargetSettings.macePlayers = !TargetSettings.macePlayers;
                    this.init();
                }
        ).bounds(cx - 135, startY, 270, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Mace Target Mobs", TargetSettings.maceMobs)),
                btn -> {
                    TargetSettings.maceMobs = !TargetSettings.maceMobs;
                    this.init();
                }
        ).bounds(cx - 135, startY + 28, 270, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§b< Back to Modules"),
                btn -> {
                    currentPage = Page.MAIN;
                    this.init();
                }
        ).bounds(cx - 135, startY + 116, 270, 20).build());
    }

    private void initTotemPage(int cx, int startY) {
        this.addRenderableWidget(Button.builder(
                Component.literal(settingText("Auto Totem", TargetSettings.autoTotem)),
                btn -> {
                    TargetSettings.autoTotem = !TargetSettings.autoTotem;
                    this.init();
                }
        ).bounds(cx - 135, startY, 270, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§fTotem Swap Speed: §b§l" + TargetSettings.totemDelay.label),
                btn -> {
                    TargetSettings.TotemDelay[] vals = TargetSettings.TotemDelay.values();
                    TargetSettings.totemDelay = vals[(TargetSettings.totemDelay.ordinal() + 1) % vals.length];
                    this.init();
                }
        ).bounds(cx - 135, startY + 28, 270, 22).build());

        this.addRenderableWidget(Button.builder(
                Component.literal("§b< Back to Modules"),
                btn -> {
                    currentPage = Page.MAIN;
                    this.init();
                }
        ).bounds(cx - 135, startY + 116, 270, 20).build());
    }

    private String moduleText(String name, boolean active) {
        return active ? "§a§l● §f" + name + " §7[§aON§7]" : "§8○ §7" + name + " §8[OFF]";
    }

    private String settingText(String name, boolean active) {
        return active ? "§b■ §f" + name + ": §aENABLED" : "§8□ §7" + name + ": §cDISABLED";
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x9006080E);

        int cx = this.width / 2;
        int top = this.height / 2 - 120;
        int left = cx - 155;
        int right = cx + 155;
        int bottom = this.height / 2 + 108;

        graphics.fill(left - 2, top - 2, right + 2, bottom + 2, 0xFF00E5FF);
        graphics.fill(left, top, right, bottom, 0xF410131C);
        graphics.fill(left, top, right, top + 24, 0xFF181D2C);
        graphics.fill(left, top + 23, right, top + 25, 0xFF00E5FF);

        graphics.drawString(this.font, "§b§lPROBOT §f§lCLIENT §7v2.5", left + 10, top + 8, 0xFFFFFFFF);
        String activeMode = "§7MODE: §a§l" + CombatMode.CURRENT.name();
        graphics.drawString(this.font, activeMode, right - this.font.width(activeMode) - 10, top + 8, 0xFFFFFFFF);

        if (currentPage == Page.MAIN) {
            int startY = this.height / 2 - 62;
            drawModuleStatusStrip(graphics, cx - 138, startY, CombatMode.CURRENT == CombatMode.Mode.SWORD);
            drawModuleStatusStrip(graphics, cx - 138, startY + 28, CombatMode.CURRENT == CombatMode.Mode.CRYSTAL);
            drawModuleStatusStrip(graphics, cx - 138, startY + 56, CombatMode.CURRENT == CombatMode.Mode.MACE);
            drawModuleStatusStrip(graphics, cx - 138, startY + 84, TargetSettings.autoTotem);
        } else if (currentPage == Page.MACE_SETTINGS) {
            graphics.drawCenteredString(this.font, "§bHigh-Altitude Legit Elytra-Mace Engine", cx, top + 92, 0xFFFFFFFF);
            graphics.drawCenteredString(this.font, "§7WindCharge -> High Rocket Climb -> Auto Chestplate Drop Smash", cx, top + 106, 0xFFAAAAAA);
        }

        graphics.fill(left + 8, bottom - 20, right - 8, bottom - 5, 0xFF0B0D14);
        String footer = "§7Keybind: §b[C] §7or §b[R-SHIFT] §8| §7Silent Aim: §aACTIVE §8| §7Safe Pearl: §aON";
        graphics.drawCenteredString(this.font, footer, cx, bottom - 16, 0xFFFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawModuleStatusStrip(GuiGraphics graphics, int x, int y, boolean active) {
        int color = active ? 0xFF00FF66 : 0xFF33394B;
        graphics.fill(x, y, x + 3, y + 22, color);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
