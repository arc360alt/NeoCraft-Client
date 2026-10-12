package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Shared check for gameplay modules that only work in your own singleplayer world. */
final class SingleplayerOnly {
    private SingleplayerOnly() {}

    /** Null when allowed; otherwise why the module can't be used right now. */
    static Component reason() {
        Minecraft mc = Minecraft.getInstance();
        boolean onServer = mc.level != null && !mc.hasSingleplayerServer();
        return onServer ? Component.translatable("sirius_ui.client.singleplayer_only") : null;
    }
}
