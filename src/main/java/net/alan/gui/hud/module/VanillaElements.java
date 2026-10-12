package net.alan.gui.hud.module;

import net.alan.gui.hud.VanillaElementModule;

/** The vanilla HUD parts that can be moved in the HUD editor. */
public final class VanillaElements {
    private VanillaElements() {}

    /** Hotbar with health, hunger, armour and experience. Always shown; only its position/size can change. */
    public static final class Hotbar extends VanillaElementModule {
        public Hotbar() { super("hotbar", true); }
        @Override public boolean listed() { return false; }
        @Override public boolean isEnabled() { return true; }
        @Override protected int[] defaultBounds(int w, int h) { return new int[]{w / 2 - 91, h - 40, 182, 40}; }
    }

    public static final class Scoreboard extends VanillaElementModule {
        public Scoreboard() { super("scoreboard", true); }
        @Override protected int[] defaultBounds(int w, int h) { return new int[]{w - 102, h / 2 - 50, 100, 100}; }
    }

    public static final class ActionBar extends VanillaElementModule {
        public ActionBar() { super("action_bar", true); }
        @Override protected int[] defaultBounds(int w, int h) { return new int[]{w / 2 - 100, h - 72, 200, 12}; }
    }

    public static final class BossBar extends VanillaElementModule {
        public BossBar() { super("boss_bar", true); }
        @Override protected int[] defaultBounds(int w, int h) { return new int[]{w / 2 - 91, 2, 182, 24}; }
    }
}
