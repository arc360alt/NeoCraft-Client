package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Shared background / text colour settings for the non-text widgets. */
final class BoxStyle {
    final BooleanSetting background;
    final ColorSetting backgroundColor;
    final ColorSetting textColor;

    BoxStyle(HudModule module, Adder adder) {
        background = adder.add(new BooleanSetting("background", "sirius_ui.setting.background", true));
        backgroundColor = adder.add(new ColorSetting("background_color", "sirius_ui.setting.background_color", 0x99111318));
        textColor = adder.add(new ColorSetting("text_color", "sirius_ui.setting.text_color", 0xFFE0E4EA));
    }

    void box(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        if (background.get()) net.alan.gui.theme.Theme.box(graphics, x, y, x + w, y + h, net.alan.gui.theme.Theme.hud(backgroundColor.get()));
    }

    interface Adder {
        <S extends net.alan.gui.hud.setting.Setting<?>> S add(S setting);
    }
}
