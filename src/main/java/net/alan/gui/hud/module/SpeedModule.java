package net.alan.gui.hud.module;

import net.alan.gui.hud.setting.ChoiceSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Horizontal movement speed. */
public class SpeedModule extends TextModule {
    private final ChoiceSetting unit = add(new ChoiceSetting("unit", "sirius_ui.setting.speed_unit", "bps", "bps", "kmh"));
    private double speed;
    private double lastX = Double.NaN;
    private double lastZ;

    public SpeedModule() {
        super("speed", false, 0F, 0.18F);
    }

    @Override
    protected String value() {
        double value = unit.is("kmh") ? speed * 3.6 : speed;
        return String.format("%.2f %s", value, unit.is("kmh") ? "km/h" : "b/s");
    }

    @Override
    protected String previewValue() {
        return "4.32 b/s";
    }

    @Override
    public void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) { lastX = Double.NaN; return; }
        if (!Double.isNaN(lastX)) {
            double dx = p.getX() - lastX, dz = p.getZ() - lastZ;
            double sample = Math.sqrt(dx * dx + dz * dz) * 20.0;
            speed = speed * 0.5 + sample * 0.5;
        }
        lastX = p.getX();
        lastZ = p.getZ();
    }
}
