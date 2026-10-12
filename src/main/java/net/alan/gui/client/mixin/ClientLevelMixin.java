package net.alan.gui.client.mixin;

import net.alan.gui.hud.Trackers;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server sends the world time about once a second; the TPS module measures how far it advanced. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    @Inject(method = "setTimeFromServer", at = @At("HEAD"))
    private void sirius$measureTps(long gameTime, CallbackInfo ci) {
        Trackers.onServerTime(gameTime);
    }
}
