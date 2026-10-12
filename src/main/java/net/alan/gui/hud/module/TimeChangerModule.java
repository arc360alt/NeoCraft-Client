package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.NumberSetting;

/** Client-side only: shows the sky at a time of your choice. */
public class TimeChangerModule extends HudModule {
    private final NumberSetting time = add(new NumberSetting("time", "sirius_ui.setting.time_of_day", 6000, 0, 23500, 500));

    public TimeChangerModule() {
        super("time_changer", Category.VISUAL, false);
    }

    @Override
    public boolean hasHud() { return false; }

    /** Replaces the clock time, keeping the day count so the moon phase stays right. */
    public long apply(long totalTicks) {
        return totalTicks - Math.floorMod(totalTicks, 24000L) + time.getInt();
    }
}
