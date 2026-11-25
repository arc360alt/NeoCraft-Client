package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.VisualTweaksModule;
import net.alan.gui.hud.module.ZoomModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * First-person hands: moved/resized by Visual Tweaks, hidden while zoomed.
 * 26.1 ItemInHandRenderer.render*; 26.2 renamed to submit*; 26.3 moved to FirstPersonHandsAndItemsRenderer.
 */
//? if >=26.3 {
/*@Mixin(net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer.class)
*///?} else {
@Mixin(net.minecraft.client.renderer.ItemInHandRenderer.class)
//?}
public abstract class HeldItemMixin {
    @Unique private boolean sirius$pushed;

    //? if >=26.2 {
    /*@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
    *///?} else {
    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    //?}
    private void sirius$hideWhileZoomed(CallbackInfo ci) {
        if (!ClientModules.active("zoom")) return;
        ZoomModule zoom = ClientModules.get("zoom");
        if (zoom.hideHand.get() && zoom.zoomLevel() > 1.05F) ci.cancel();
    }

    //? if >=26.2 {
    /*@Inject(method = "submitArmWithItem", at = @At("HEAD"))
    *///?} else {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    //?}
    private void sirius$moveHand(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose, @Local(argsOnly = true) InteractionHand hand) {
        sirius$pushed = false;
        if (!ClientModules.active("visual_tweaks")) return;
        VisualTweaksModule v = ClientModules.get("visual_tweaks");
        if (!v.movesHand()) return;
        var player = Minecraft.getInstance().player;
        HumanoidArm arm = player == null ? HumanoidArm.RIGHT
                : hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float side = arm == HumanoidArm.RIGHT ? 1F : -1F;
        pose.pushPose();
        pose.translate(v.handX() * side, v.handY(), v.handZ());
        float s = v.handScale();
        pose.scale(s, s, s);
        sirius$pushed = true;
    }

    //? if >=26.2 {
    /*@Inject(method = "submitArmWithItem", at = @At("RETURN"))
    *///?} else {
    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    //?}
    private void sirius$restoreHand(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        if (sirius$pushed) {
            pose.popPose();
            sirius$pushed = false;
        }
    }
}
