package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.NumberSetting;
import net.alan.gui.render.ScaledImage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/** Shows the client logo on the HUD. */
public class IconModule extends HudModule {
    private static final ScaledImage LOGO = new ScaledImage(
            Identifier.fromNamespaceAndPath("sirius_ui", "textures/gui/images/title/cornertitle.png"),
            Identifier.fromNamespaceAndPath("sirius_ui", "dynamic/hud_icon"));
    private final NumberSetting size = add(new NumberSetting("size", "sirius_ui.setting.height", 16, 8, 48, 1));
    private final NumberSetting opacity = add(new NumberSetting("opacity", "sirius_ui.setting.opacity", 1.0, 0.1, 1.0, 0.05));

    public IconModule() {
        super("icon", Category.HUD, false, 0.0F, 1.0F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        int[] size = LOGO.draw(g, 0, 0, this.size.getInt(), opacity.getFloat(), scale());
        width = Math.max(1, size[0]);
        height = Math.max(1, size[1]);
    }
}
