package net.alan.gui.hud.module;

import net.alan.gui.hud.Trackers;

/** Server ticks per second, measured from world time updates. */
public class TpsModule extends TextModule {

    public TpsModule() {
        super("tps", false, 0F, 0.24F);
    }

    @Override
    protected String value() {
        return String.format("%.1f", Trackers.tps());
    }

    @Override
    protected String previewValue() {
        return "20.0";
    }
}
