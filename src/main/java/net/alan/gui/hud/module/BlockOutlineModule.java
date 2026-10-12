package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.NumberSetting;

/** Colour and thickness of the outline around the block you are looking at. */
public class BlockOutlineModule extends HudModule {
    private final ColorSetting color = add(new ColorSetting("color", "sirius_ui.setting.color", 0xFFD946EF));
    private final NumberSetting thickness = add(new NumberSetting("thickness", "sirius_ui.setting.thickness", 3, 1, 10, 0.5));

    public BlockOutlineModule() {
        super("block_outline", Category.VISUAL, false);
    }

    @Override
    public boolean hasHud() { return false; }

    public int color() { return color.get(); }
    public float thickness() { return thickness.getFloat(); }
}
