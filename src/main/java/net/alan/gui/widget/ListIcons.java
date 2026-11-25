package net.alan.gui.widget;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Map;

/**
 * Small pixel-art icons for list buttons (pack select/unselect/move, etc.).
 * Drawn with fills so they never depend on font glyph coverage or the file's text encoding.
 * Usage in JSON: {@code "icon": "check"} on a pack list button.
 */
public final class ListIcons {
    private ListIcons() {}

    private static final Map<String, String[]> ICONS = Map.of(
        "check", new String[]{
            "......#",
            ".....##",
            "#...##.",
            "##.##..",
            ".###...",
            "..#...."
        },
        "cross", new String[]{
            "##...##",
            ".##.##.",
            "..###..",
            ".##.##.",
            "##...##"
        },
        "plus", new String[]{
            "..##..",
            "..##..",
            "######",
            "######",
            "..##..",
            "..##.."
        },
        "minus", new String[]{
            "######",
            "######"
        },
        "arrow_up", new String[]{
            "...#...",
            "..###..",
            ".#####.",
            "#######"
        },
        "arrow_down", new String[]{
            "#######",
            ".#####.",
            "..###..",
            "...#..."
        },
        "lock", new String[]{
            ".###.",
            "#...#",
            "#...#",
            "#####",
            "##.##",
            "##.##",
            "#####"
        }
    );

    public static boolean has(String name) {
        return name != null && ICONS.containsKey(name);
    }

    /** Draws the icon centred in the given box. */
    public static void draw(GuiGraphicsExtractor g, String name, int x, int y, int w, int h, int color, boolean shadow) {
        String[] rows = ICONS.get(name);
        if (rows == null) return;
        int iw = rows[0].length();
        int ih = rows.length;
        int ox = x + (w - iw) / 2;
        int oy = y + (h - ih) / 2;
        if (shadow) {
            int a = (color >>> 24) & 0xFF;
            int shadowColor = ((a * 3 / 4) << 24) | ((color & 0xFCFCFC) >> 2);
            paint(g, rows, ox + 1, oy + 1, shadowColor);
        }
        paint(g, rows, ox, oy, color);
    }

    private static void paint(GuiGraphicsExtractor g, String[] rows, int ox, int oy, int color) {
        for (int r = 0; r < rows.length; r++) {
            String row = rows[r];
            int c = 0;
            while (c < row.length()) {
                if (row.charAt(c) != '#') { c++; continue; }
                int start = c;
                while (c < row.length() && row.charAt(c) == '#') c++;
                g.fill(ox + start, oy + r, ox + c, oy + r + 1, color);
            }
        }
    }
}
