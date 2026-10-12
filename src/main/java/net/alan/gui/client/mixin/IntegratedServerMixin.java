package net.alan.gui.client.mixin;

import net.alan.gui.data.source.GameRulesBridge;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * World creation no longer takes game rules, so rules picked in the JSON create-world screen are
 * applied as soon as the freshly created integrated server has started.
 */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin {
    @Inject(method = "initServer", at = @At("RETURN"))
    private void sirius$applyPendingGameRules(CallbackInfoReturnable<Boolean> cir) {
        GameRules pending = GameRulesBridge.takePendingRules();
        if (pending != null && cir.getReturnValueZ()) {
            IntegratedServer server = (IntegratedServer) (Object) this;
            server.getGameRules().setAll(pending, server);
        }
    }
}
