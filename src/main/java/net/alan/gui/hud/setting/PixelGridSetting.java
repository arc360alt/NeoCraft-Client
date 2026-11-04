package net.alan.gui.hud.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

/**
 * A small square image (e.g. a hand-drawn crosshair): one ARGB colour per pixel, 0 = empty. Edited in its
 * own screen, so it isn't listed in the settings screen. Saved as one string per row of 8-digit hex colours.
 */
public class PixelGridSetting extends Setting<int[]> {
    private final int size;

    public PixelGridSetting(String id, String nameKey, int size, int[] defaultPixels) {
        super(id, nameKey, defaultPixels.clone());
        this.size = size;
        this.value = defaultPixels.clone();
    }

    public int size() { return size; }

    public int get(int x, int y) { return value[y * size + x]; }

    public void set(int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < size && y < size) value[y * size + x] = argb;
    }

    public void clear() { java.util.Arrays.fill(value, 0); }

    @Override public boolean visible() { return false; }

    @Override
    public void reset() { this.value = defaults().clone(); }

    @Override
    public JsonElement toJson() {
        JsonArray rows = new JsonArray();
        for (int y = 0; y < size; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < size; x++) row.append(String.format("%08X", get(x, y)));
            rows.add(row.toString());
        }
        return rows;
    }

    @Override
    public void fromJson(JsonElement json) {
        JsonArray rows = json.getAsJsonArray();
        int[] pixels = new int[size * size];
        for (int y = 0; y < Math.min(size, rows.size()); y++) {
            String row = rows.get(y).getAsString();
            for (int x = 0; x < size && (x + 1) * 8 <= row.length(); x++) {
                pixels[y * size + x] = (int) Long.parseLong(row.substring(x * 8, x * 8 + 8), 16);
            }
        }
        this.value = pixels;
    }
}
