package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;

/** Number of in-game days. */
public class DayCounterModule extends TextModule {

    public DayCounterModule() {
        super("day_counter", false, 1F, 0.12F);
    }

    @Override
    protected String value() {
        if (Minecraft.getInstance().level == null) return null;
        return String.valueOf(Minecraft.getInstance().level.getOverworldClockTime() / 24000L + 1);
    }

    @Override
    protected String previewValue() {
        return "12";
    }
}
