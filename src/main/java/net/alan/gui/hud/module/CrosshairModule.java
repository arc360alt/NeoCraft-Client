package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.alan.gui.hud.setting.ActionSetting;
import net.alan.gui.hud.setting.PixelGridSetting;
import net.alan.gui.hud.screen.CrosshairEditorScreen;
import net.alan.gui.util.McCompat;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Replaces the vanilla crosshair with a configurable one (drawn from the crosshair hook, not as a movable widget). */
public class CrosshairModule extends HudModule {
    private final ChoiceSetting shape = add(new ChoiceSetting("shape", "sirius_ui.setting.crosshair_shape", "cross", "cross", "cross_dot", "dot", "circle", "t", "custom"));
    private final NumberSetting size = add(new NumberSetting("size", "sirius_ui.setting.size", 5, 1, 20, 1));
    private final NumberSetting gap = add(new NumberSetting("gap", "sirius_ui.setting.gap", 2, 0, 10, 1));
    private final NumberSetting thickness = add(new NumberSetting("thickness", "sirius_ui.setting.thickness", 1, 1, 4, 1));
    private final ColorSetting color = add(new ColorSetting("color", "sirius_ui.setting.color", 0xFFFFFFFF));
    private final BooleanSetting outline = add(new BooleanSetting("outline", "sirius_ui.setting.outline", true));
    private final PixelGridSetting pixels = add(new PixelGridSetting("pixels", "sirius_ui.setting.crosshair_pixels", GRID, defaultPixels()));
    private final ActionSetting editor = add(new ActionSetting("editor", "sirius_ui.setting.crosshair_editor", "sirius_ui.crosshair_editor.open",
            from -> McCompat.setScreen(new CrosshairEditorScreen(from, this))));

    /** Side length of the hand-drawn crosshair grid (odd, so it has a centre pixel). */
    public static final int GRID = 15;

    private static int[] defaultPixels() {
        int[] p = new int[GRID * GRID];
        int c = GRID / 2;
        for (int i = 2; i < 6; i++) {
            p[c * GRID + c - i] = p[c * GRID + c + i] = 0xFFFFFFFF;
            p[(c - i) * GRID + c] = p[(c + i) * GRID + c] = 0xFFFFFFFF;
        }
        p[c * GRID + c] = 0xFFFFFFFF;
        return p;
    }

    public PixelGridSetting pixels() { return pixels; }
    public ColorSetting color() { return color; }
    public boolean outlined() { return outline.get(); }

    public void useCustomShape() { shape.set("custom"); }

    public CrosshairModule() {
        super("crosshair", Category.VISUAL, false);
    }

    @Override
    public boolean hasHud() { return false; }

    /** Draws the crosshair centred on the screen. */
    public void draw(GuiGraphicsExtractor g) {
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        if (shape.is("custom")) {
            drawPixels(g, cx - GRID / 2, cy - GRID / 2, 1, outline.get());
            return;
        }
        if (outline.get()) drawShape(g, cx, cy, 0xC0000000, 1);
        drawShape(g, cx, cy, color.get(), 0);
    }

    /** Draws the hand-drawn grid with its top-left at (x, y), each pixel {@code scale} px wide. */
    public void drawPixels(GuiGraphicsExtractor g, int x, int y, int scale, boolean withOutline) {
        if (withOutline) {
            // Outline only the empty cells around the drawing, so it never shows through translucent pixels
            for (int py = -1; py <= GRID; py++) for (int px = -1; px <= GRID; px++) {
                if (filled(px, py) || !touchesFilled(px, py)) continue;
                g.fill(x + px * scale, y + py * scale, x + (px + 1) * scale, y + (py + 1) * scale, 0xC0000000);
            }
        }
        for (int py = 0; py < GRID; py++) for (int px = 0; px < GRID; px++) {
            int c = pixels.get(px, py);
            if (c != 0) g.fill(x + px * scale, y + py * scale, x + (px + 1) * scale, y + (py + 1) * scale, c);
        }
    }

    private boolean filled(int px, int py) {
        return px >= 0 && py >= 0 && px < GRID && py < GRID && pixels.get(px, py) != 0;
    }

    private boolean touchesFilled(int px, int py) {
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            if (filled(px + dx, py + dy)) return true;
        }
        return false;
    }

    private void drawShape(GuiGraphicsExtractor g, int cx, int cy, int c, int grow) {
        int s = size.getInt(), gp = gap.getInt(), t = thickness.getInt();
        int lo = -(t / 2) - grow, hi = t - t / 2 + grow;
        boolean cross = shape.is("cross") || shape.is("cross_dot") || shape.is("t");
        if (cross) {
            g.fill(cx - gp - s - grow, cy + lo, cx - gp + grow, cy + hi, c);
            g.fill(cx + gp - grow, cy + lo, cx + gp + s + grow, cy + hi, c);
            g.fill(cx + lo, cy + gp - grow, cx + hi, cy + gp + s + grow, c);
            if (!shape.is("t")) g.fill(cx + lo, cy - gp - s - grow, cx + hi, cy - gp + grow, c);
        }
        if (shape.is("dot") || shape.is("cross_dot")) {
            g.fill(cx + lo, cy + lo, cx + hi, cy + hi, c);
        }
        if (shape.is("circle")) {
            int r = s + gp;
            for (int a = 0; a < 360; a += 6) {
                double rad = Math.toRadians(a);
                int px = cx + (int) Math.round(Math.cos(rad) * r);
                int py = cy + (int) Math.round(Math.sin(rad) * r);
                g.fill(px + lo, py + lo, px + hi, py + hi, c);
            }
        }
    }
}
