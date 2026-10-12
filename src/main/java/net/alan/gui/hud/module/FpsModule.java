package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;

/** Frames per second. */
public class FpsModule extends TextModule {

    public FpsModule() {
        super("fps", true, 0F, 0F);
    }

    @Override
    protected String value() {
        return String.valueOf(Minecraft.getInstance().getFps());
    }

    @Override
    protected String previewValue() {
        return "144";
    }
}
