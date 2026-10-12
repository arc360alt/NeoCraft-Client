package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.ZoomModule;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: narrows the field of view while the zoom key is held. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void sirius$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
        if (ClientModules.active("zoom")) {
            cir.setReturnValue(ClientModules.<ZoomModule>get("zoom").apply(cir.getReturnValue(), partialTick));
        }
    }
}
