package net.alan.gui.theme;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.NumberSetting;

/** Settings of the colour theme; {@link Theme} reads them. */
public class ThemeModule extends HudModule {
    /** Preset id -> {tint, accent}. The tint is the hue panels and sprites are shifted towards. */
    private static final String[] PRESETS = {"neocraft", "midnight", "ocean", "forest", "crimson", "amethyst", "sunset", "graphite", "custom"};
    private static final int[][] PRESET_COLORS = {
            {0xFF111318, 0xFFD946EF},
            {0xFF3A5BD9, 0xFF6C8CFF},
            {0xFF1FA3A3, 0xFF3FD6C6},
            {0xFF2F9E4F, 0xFF5BD67A},
            {0xFFC23A3A, 0xFFFF5C5C},
            {0xFF8A45D6, 0xFFB57BFF},
            {0xFFE07A2E, 0xFFFFA14F},
            {0xFF808080, 0xFFE0E4EA},
    };

    private final ChoiceSetting preset = add(new ChoiceSetting("preset", "sirius_ui.setting.theme_preset", "neocraft", PRESETS));
    private final ColorSetting customTint = add(new ColorSetting("tint", "sirius_ui.setting.theme_tint", 0xFF5599FF));
    private final ColorSetting customAccent = add(new ColorSetting("accent", "sirius_ui.setting.theme_accent", 0xFFD946EF));
    private final NumberSetting strength = add(new NumberSetting("strength", "sirius_ui.setting.theme_strength", 0.35, 0, 1, 0.05));
    private final NumberSetting opacity = add(new NumberSetting("opacity", "sirius_ui.setting.panel_opacity", 1.0, 0.3, 1.0, 0.05));
    private final ChoiceSetting corners = add(new ChoiceSetting("corners", "sirius_ui.setting.corners", "square", "square", "rounded"));
    private final BooleanSetting menus = add(new BooleanSetting("menus", "sirius_ui.setting.theme_menus", true));
    private final BooleanSetting hud = add(new BooleanSetting("hud", "sirius_ui.setting.theme_hud", true));

    public ThemeModule() {
        super("theme", Category.VISUAL, true);
    }

    @Override public boolean hasHud() { return false; }

    private boolean isDefault() { return preset.is("neocraft"); }

    private int tint() {
        if (preset.is("custom")) return customTint.get();
        int i = preset.options().indexOf(preset.get());
        return PRESET_COLORS[Math.max(0, i)][0];
    }

    int accent() {
        if (preset.is("custom")) return customAccent.get() | 0xFF000000;
        int i = preset.options().indexOf(preset.get());
        return PRESET_COLORS[Math.max(0, i)][1];
    }

    boolean rounded() { return corners.is("rounded"); }
    boolean applyToMenus() { return menus.get(); }
    boolean applyToHud() { return hud.get(); }

    /** White lerped a little towards the tint, so grey sprites pick up the theme hue. */
    int spriteTint() {
        if (isDefault() || !menus.get()) return 0xFFFFFFFF;
        float s = strength.getFloat() * 0.6F;
        int t = tint();
        int r = Math.round(255 + (((t >> 16) & 0xFF) - 255) * s);
        int g = Math.round(255 + (((t >> 8) & 0xFF) - 255) * s);
        int b = Math.round(255 + ((t & 0xFF) - 255) * s);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Shifts a dark, near-grey colour towards the tint and applies the panel opacity. */
    int remap(int argb) {
        int a = argb >>> 24, r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        int max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        boolean palette = max <= 0x50 && max - min <= 0x14;
        if (!palette) return argb;
        if (!isDefault()) {
            int t = tint();
            float s = strength.getFloat();
            // Tint at the colour's own brightness, then blend by the strength
            float lum = (r + g + b) / 3F / 255F;
            float tl = Math.max(0.05F, (((t >> 16) & 0xFF) + ((t >> 8) & 0xFF) + (t & 0xFF)) / 3F / 255F);
            float k = lum / tl;
            r = clamp(Math.round(r + (((t >> 16) & 0xFF) * k - r) * s));
            g = clamp(Math.round(g + (((t >> 8) & 0xFF) * k - g) * s));
            b = clamp(Math.round(b + ((t & 0xFF) * k - b) * s));
        }
        a = clamp(Math.round(a * opacity.getFloat()));
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }
}
