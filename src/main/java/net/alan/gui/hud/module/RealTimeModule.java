package net.alan.gui.hud.module;

import net.alan.gui.hud.setting.BooleanSetting;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Your computer's clock. */
public class RealTimeModule extends TextModule {
    private final BooleanSetting twelveHour = add(new BooleanSetting("twelve_hour", "sirius_ui.setting.twelve_hour", false));
    private final BooleanSetting seconds = add(new BooleanSetting("seconds", "sirius_ui.setting.show_seconds", false));

    public RealTimeModule() {
        super("real_time", false, 1F, 0F);
    }

    @Override
    protected String value() {
        String pattern = (twelveHour.get() ? "h:mm" : "HH:mm") + (seconds.get() ? ":ss" : "") + (twelveHour.get() ? " a" : "");
        return LocalTime.now().format(DateTimeFormatter.ofPattern(pattern));
    }

    @Override
    protected String previewValue() {
        return "12:00";
    }
}
