package net.alan.gui.hud.module;

import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/** Player position, with optional facing direction. */
public class CoordinatesModule extends TextModule {
    private final ChoiceSetting decimals = add(new ChoiceSetting("decimals", "sirius_ui.setting.decimals", "0", "0", "1", "2"));
    private final BooleanSetting direction = add(new BooleanSetting("direction", "sirius_ui.setting.show_direction", true));

    public CoordinatesModule() {
        super("coordinates", true, 0F, 0.06F);
    }

    @Override
    protected String value() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return null;
        String f = "%." + decimals.get() + "f";
        String pos = String.format(f + ", " + f + ", " + f, p.getX(), p.getY(), p.getZ());
        return direction.get() ? pos + " (" + facing(p.getYRot()) + ")" : pos;
    }

    @Override
    protected String previewValue() {
        return "128, 64, -256 (N)";
    }

    static String facing(float yaw) {
        String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        return dirs[Math.floorMod(Math.round(yaw / 45.0F), 8)];
    }
}
