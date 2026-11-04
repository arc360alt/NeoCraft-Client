package net.alan.gui.theme;

import net.alan.gui.Config;
import net.alan.gui.hud.ClientModules;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The active colour theme. Everything NeoCraft draws asks here for its accent, background tint and
 * sprite tint, so changing the theme recolours menus, HUD modules and container skins at once.
 *
 * <p>The built-in palette is a set of dark, nearly grey colours around {@link #BASE}. {@link #remap}
 * shifts those towards the theme's tint and applies the panel opacity; any other colour (text, item
 * colours, the green "on" switch) is left alone.
 */
public final class Theme {
    /** The darkest panel colour of the default palette; theme tints are applied relative to it. */
    public static final int BASE = 0x111318;
    public static final int DEFAULT_ACCENT = 0xFFD946EF;

    private Theme() {}

    private static ThemeModule module() {
        return ClientModules.get("theme");
    }

    private static boolean active() {
        ThemeModule m = module();
        return m != null && m.isEnabled() && Config.ENABLE_CUSTOM_UI.get();
    }

    public static int accent() {
        return active() ? module().accent() : DEFAULT_ACCENT;
    }

    /** Multiplied into every NeoCraft sprite (buttons, panels, sliders, container skins). */
    public static int spriteTint() {
        return active() ? module().spriteTint() : 0xFFFFFFFF;
    }

    public static boolean rounded() {
        return active() && module().rounded();
    }

    /** Recolours a menu background colour. */
    public static int remap(int argb) {
        if (!active() || !module().applyToMenus()) return argb;
        return module().remap(argb);
    }

    /** Recolours a HUD module background colour. */
    public static int hud(int argb) {
        if (!active() || !module().applyToHud()) return argb;
        return module().remap(argb);
    }

    /** Fills a box, with 1px rounded corners when the theme asks for them. */
    public static void box(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
        if (!rounded() || x2 - x1 < 4 || y2 - y1 < 4) {
            g.fill(x1, y1, x2, y2, color);
            return;
        }
        g.fill(x1 + 1, y1, x2 - 1, y2, color);
        g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }
}
