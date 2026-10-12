package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A heading strip like in Bedrock / many PvP clients. */
public class CompassModule extends HudModule {
    private static final String[] POINTS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
    private final NumberSetting stripWidth = add(new NumberSetting("strip_width", "sirius_ui.setting.width", 160, 80, 300, 10));
    private final BooleanSetting degrees = add(new BooleanSetting("degrees", "sirius_ui.setting.show_degrees", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    public CompassModule() {
        super("compass", Category.HUD, false, 0.5F, 0.0F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        Font font = Minecraft.getInstance().font;
        float yaw = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getYRot() : 180;
        yaw = (yaw % 360 + 360) % 360;
        width = stripWidth.getInt();
        height = degrees.get() ? 24 : 14;
        style.box(g, 0, 0, width, height);
        float pxPerDegree = 1.5F;
        int center = width / 2;
        g.enableScissor(0, 0, width, height);
        for (int d = 0; d < 360; d += 15) {
            float diff = ((d - yaw + 540) % 360) - 180;
            int x = Math.round(center + diff * pxPerDegree);
            if (x < -10 || x > width + 10) continue;
            if (d % 45 == 0) {
                String label = POINTS[(d / 45) % 8];
                int color = label.equals("N") ? 0xFFFF5555 : style.textColor.get();
                g.text(font, label, x - font.width(label) / 2, 3, color, true);
            } else {
                g.fill(x, 4, x + 1, 9, 0x80E0E4EA);
            }
        }
        g.disableScissor();
        g.fill(center, 0, center + 1, 2, 0xFFFFFFFF);
        if (degrees.get()) {
            String text = Math.round(yaw) + "°";
            g.text(font, text, center - font.width(text) / 2, 14, 0xFF8A93A3, true);
        }
    }
}
