package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.VisualTweaksModule;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clear water: skips the blue-ish texture drawn over the screen underwater. Renamed renderWater -> submitWater in 26.2. */
@Mixin(ScreenEffectRenderer.class)
public abstract class WaterOverlayMixin {
    //? if >=26.2 {
    /*@Inject(method = "submitWater", at = @At("HEAD"), cancellable = true)
    *///?} else {
    @Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
    //?}
    private static void sirius$hideWaterOverlay(CallbackInfo ci) {
        if (ClientModules.active("visual_tweaks") && ClientModules.<VisualTweaksModule>get("visual_tweaks").hideWaterOverlay()) {
            ci.cancel();
        }
    }
}
