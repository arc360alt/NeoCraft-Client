package net.alan.gui.hud.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** An ARGB colour, picked from a palette or by hue/alpha sliders in the settings screen. */
public class ColorSetting extends Setting<Integer> {
    public static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFE0E4EA, 0xFFB4BAC4, 0xFF6B7380, 0xFF000000,
            0xFFFF5555, 0xFFFFAA00, 0xFFFFFF55, 0xFF55FF55, 0xFF4CC86E,
            0xFF55FFFF, 0xFF5599FF, 0xFFAA55FF, 0xFFFF55FF, 0xFFD946EF
    };

    public ColorSetting(String id, String nameKey, int defaultValue) {
        super(id, nameKey, defaultValue);
    }

    public int alpha() { return get() >>> 24; }

    public void setAlpha(int alpha) {
        set((Math.max(0, Math.min(255, alpha)) << 24) | (get() & 0xFFFFFF));
    }

    /** Next palette colour, keeping the current alpha. */
    public void cycle(int direction) {
        int rgb = get() & 0xFFFFFF;
        int index = 0;
        for (int i = 0; i < PALETTE.length; i++) {
            if ((PALETTE[i] & 0xFFFFFF) == rgb) { index = i; break; }
        }
        int next = PALETTE[Math.floorMod(index + direction, PALETTE.length)];
        set((get() & 0xFF000000) | (next & 0xFFFFFF));
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(String.format("#%08X", get())); }
    @Override
    public void fromJson(JsonElement json) {
        String s = json.getAsString().replace("#", "");
        set((int) Long.parseLong(s, 16));
    }
}
