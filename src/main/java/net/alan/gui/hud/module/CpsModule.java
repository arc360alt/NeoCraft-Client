package net.alan.gui.hud.module;

import net.alan.gui.hud.Trackers;
import net.alan.gui.hud.setting.ChoiceSetting;

/** Mouse clicks per second. */
public class CpsModule extends TextModule {
    private final ChoiceSetting mode = add(new ChoiceSetting("mode", "sirius_ui.setting.cps_mode", "both", "both", "left", "right"));

    public CpsModule() {
        super("cps", false, 0F, 0.06F);
    }

    @Override
    protected String value() {
        if (mode.is("left")) return String.valueOf(Trackers.leftCps());
        if (mode.is("right")) return String.valueOf(Trackers.rightCps());
        return Trackers.leftCps() + " | " + Trackers.rightCps();
    }

    @Override
    protected String previewValue() {
        return "8 | 2";
    }
}
