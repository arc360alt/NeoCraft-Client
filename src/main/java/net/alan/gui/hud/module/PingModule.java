package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Latency to the server. */
public class PingModule extends TextModule {

    public PingModule() {
        super("ping", false, 0F, 0.12F);
    }

    @Override
    protected String value() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null || mc.player == null) return null;
        PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
        return (info != null ? info.getLatency() : 0) + " ms";
    }

    @Override
    protected String previewValue() {
        return "42 ms";
    }
}
