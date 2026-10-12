package net.alan.gui.hud.module;

import net.alan.gui.hud.setting.BooleanSetting;
import net.minecraft.client.Minecraft;

/** Time of day in the world. */
public class GameTimeModule extends TextModule {
    private final BooleanSetting twelveHour = add(new BooleanSetting("twelve_hour", "sirius_ui.setting.twelve_hour", false));

    public GameTimeModule() {
        super("game_time", false, 1F, 0.06F);
    }

    @Override
    protected String value() {
        if (Minecraft.getInstance().level == null) return null;
        long t = Math.floorMod(Minecraft.getInstance().level.getOverworldClockTime() + 6000, 24000L);
        int hour = (int) (t / 1000);
        int minute = (int) (t % 1000 * 60 / 1000);
        if (twelveHour.get()) {
            return String.format("%d:%02d %s", hour % 12 == 0 ? 12 : hour % 12, minute, hour < 12 ? "AM" : "PM");
        }
        return String.format("%02d:%02d", hour, minute);
    }

    @Override
    protected String previewValue() {
        return "06:00";
    }
}
