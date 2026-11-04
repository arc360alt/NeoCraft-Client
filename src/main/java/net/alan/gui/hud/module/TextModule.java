package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;

/**
 * Base for the common "Label: value" readouts (FPS, ping, coordinates, ...). Subclasses only supply
 * {@link #value()}; the box, colours, brackets and label toggle come from here.
 */
public abstract class TextModule extends HudModule {
    protected final ColorSetting textColor = add(new ColorSetting("text_color", "sirius_ui.setting.text_color", 0xFFE0E4EA));
    protected final ColorSetting labelColor = add(new ColorSetting("label_color", "sirius_ui.setting.label_color", 0xFF8A93A3));
    protected final BooleanSetting showLabel = add(new BooleanSetting("show_label", "sirius_ui.setting.show_label", true));
    protected final BooleanSetting background = add(new BooleanSetting("background", "sirius_ui.setting.background", true));
    protected final ColorSetting backgroundColor = add(new ColorSetting("background_color", "sirius_ui.setting.background_color", 0x99111318));
    protected final BooleanSetting shadow = add(new BooleanSetting("shadow", "sirius_ui.setting.shadow", true));
    protected final ChoiceSetting brackets = add(new ChoiceSetting("brackets", "sirius_ui.setting.brackets", "none", "none", "square", "round"));

    protected TextModule(String id, boolean defaultEnabled, float defaultX, float defaultY) {
        super(id, Category.HUD, defaultEnabled, defaultX, defaultY);
    }

    /** Label shown before the value; defaults to the module name. */
    protected String label() {
        return I18n.get(nameKey());
    }

    /** Current value, or null to draw nothing. */
    protected abstract String value();

    /** Value shown in the HUD editor when there is no live value (e.g. on the title screen). */
    protected String previewValue() {
        return "0";
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, float delta, boolean preview) {
        String value = Minecraft.getInstance().level != null ? value() : null;
        if (value == null) {
            if (!preview) return;
            value = previewValue();
        }
        Font font = Minecraft.getInstance().font;
        String open = brackets.is("square") ? "[" : brackets.is("round") ? "(" : "";
        String close = brackets.is("square") ? "]" : brackets.is("round") ? ")" : "";
        String label = showLabel.get() ? label() : "";
        String labelPart = open + (label.isEmpty() ? "" : label + ": ");
        String valuePart = value + close;

        boolean box = background.get();
        int pad = box ? 4 : 0;
        width = font.width(labelPart) + font.width(valuePart) + pad * 2;
        height = font.lineHeight - 1 + (box ? 6 : 0);
        if (box) {
            net.alan.gui.theme.Theme.box(graphics, 0, 0, width, height, net.alan.gui.theme.Theme.hud(backgroundColor.get()));
        }
        int ty = box ? 3 : 0;
        graphics.text(font, labelPart, pad, ty, labelColor.get(), shadow.get());
        graphics.text(font, valuePart, pad + font.width(labelPart), ty, textColor.get(), shadow.get());
    }
}
