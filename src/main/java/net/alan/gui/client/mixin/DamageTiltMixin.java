package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.CombatVisualsModule;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Scales the camera tilt when you take damage. */
@Mixin(GameRenderer.class)
public abstract class DamageTiltMixin {
    @ModifyExpressionValue(method = "bobHurt", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
    private double sirius$scaleTilt(double original) {
        if (!ClientModules.active("combat_visuals")) return original;
        return original * ClientModules.<CombatVisualsModule>get("combat_visuals").tiltScale();
    }
}
