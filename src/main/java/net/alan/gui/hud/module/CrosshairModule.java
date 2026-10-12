package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Replaces the vanilla crosshair with a configurable one (drawn from the crosshair hook, not as a movable widget). */
public class CrosshairModule extends HudModule {
    private final ChoiceSetting shape = add(new ChoiceSetting("shape", "sirius_ui.setting.crosshair_shape", "cross", "cross", "cross_dot", "dot", "circle", "t"));
    private final NumberSetting size = add(new NumberSetting("size", "sirius_ui.setting.size", 5, 1, 20, 1));
    private final NumberSetting gap = add(new NumberSetting("gap", "sirius_ui.setting.gap", 2, 0, 10, 1));
    private final NumberSetting thickness = add(new NumberSetting("thickness", "sirius_ui.setting.thickness", 1, 1, 4, 1));
    private final ColorSetting color = add(new ColorSetting("color", "sirius_ui.setting.color", 0xFFFFFFFF));
    private final BooleanSetting outline = add(new BooleanSetting("outline", "sirius_ui.setting.outline", true));

    public CrosshairModule() {
        super("crosshair", Category.VISUAL, false);
    }

    @Override
    public boolean hasHud() { return false; }

    /** Draws the crosshair centred on the screen. */
    public void draw(GuiGraphicsExtractor g) {
        int cx = g.guiWidth() / 2;
        int cy = g.guiHeight() / 2;
        if (outline.get()) drawShape(g, cx, cy, 0xC0000000, 1);
        drawShape(g, cx, cy, color.get(), 0);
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
