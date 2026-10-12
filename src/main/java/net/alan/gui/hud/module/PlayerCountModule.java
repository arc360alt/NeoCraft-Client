package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;

/** Players online. */
public class PlayerCountModule extends TextModule {

    public PlayerCountModule() {
        super("player_count", false, 1F, 0.24F);
    }

    @Override
    protected String value() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return null;
        return String.valueOf(mc.getConnection().getOnlinePlayers().size());
    }

    @Override
    protected String previewValue() {
        return "12";
    }
}
