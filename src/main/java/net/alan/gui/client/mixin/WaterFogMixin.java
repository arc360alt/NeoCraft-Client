package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.VisualTweaksModule;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.WaterFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Clear water: pushes the underwater fog further away. */
@Mixin(WaterFogEnvironment.class)
public abstract class WaterFogMixin {
    @Inject(method = "setupFog", at = @At("RETURN"))
    private void sirius$clearWater(FogData fog, Camera camera, ClientLevel level, float renderDistance, DeltaTracker delta, CallbackInfo ci) {
        if (!ClientModules.active("visual_tweaks")) return;
        float scale = ClientModules.<VisualTweaksModule>get("visual_tweaks").waterFogScale();
        if (scale == 1F) return;
        fog.environmentalEnd = Math.min(fog.environmentalEnd * scale, Math.max(fog.environmentalEnd, renderDistance));
    }
}
