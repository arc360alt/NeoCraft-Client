package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;

/** Block light level at your feet. */
public class LightLevelModule extends TextModule {

    public LightLevelModule() {
        super("light_level", false, 0F, 0.36F);
    }

    @Override
    protected String value() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return String.valueOf(mc.level.getMaxLocalRawBrightness(mc.player.blockPosition()));
    }

    @Override
    protected String previewValue() {
        return "15";
    }
}
