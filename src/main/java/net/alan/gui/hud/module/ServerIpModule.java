package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/** Address of the server you are on. */
public class ServerIpModule extends TextModule {

    public ServerIpModule() {
        super("server_ip", false, 1F, 0.18F);
    }

    @Override
    protected String value() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getCurrentServer() != null) return mc.getCurrentServer().ip;
        return mc.hasSingleplayerServer() ? I18n.get("menu.singleplayer") : null;
    }

    @Override
    protected String previewValue() {
        return "play.example.net";
    }
}
