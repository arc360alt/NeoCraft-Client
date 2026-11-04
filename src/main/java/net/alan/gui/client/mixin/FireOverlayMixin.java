package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.CombatVisualsModule;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Low fire": moves the on-fire screen overlay down and makes it fainter. Renamed renderFire -> submitFire in 26.2. */
@Mixin(ScreenEffectRenderer.class)
public abstract class FireOverlayMixin {
    private static CombatVisualsModule sirius$visuals() {
        return ClientModules.active("combat_visuals") ? ClientModules.get("combat_visuals") : null;
    }

    //? if >=26.2 {
    /*@Inject(method = "submitFire", at = @At("HEAD"))
    private static void sirius$lowerFire(PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
    *///?} else {
    @Inject(method = "renderFire", at = @At("HEAD"))
    private static void sirius$lowerFire(PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
    //?}
        CombatVisualsModule v = sirius$visuals();
        poseStack.pushPose();
        if (v != null) poseStack.translate(0, -v.fireDrop(), 0);
    }

    //? if >=26.2 {
    /*@Inject(method = "submitFire", at = @At("RETURN"))
    private static void sirius$restore(PoseStack poseStack, net.minecraft.client.renderer.SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo ci) {
    *///?} else {
    @Inject(method = "renderFire", at = @At("RETURN"))
    private static void sirius$restore(PoseStack poseStack, net.minecraft.client.renderer.MultiBufferSource buffers, TextureAtlasSprite sprite, CallbackInfo ci) {
    //?}
        poseStack.popPose();
    }

    //? if >=26.2 {
    /*@org.spongepowered.asm.mixin.injection.ModifyArg(method = "buildFireQuad", index = 8, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;buildSpriteQuad(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;FFFFFI)V"))
    private static int sirius$fadeFire(int color) {
        CombatVisualsModule v = sirius$visuals();
        return v == null ? color : Math.round((color >>> 24) * v.fireAlpha()) << 24 | (color & 0xFFFFFF);
    }
    *///?} else {
    @WrapOperation(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;setColor(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private static VertexConsumer sirius$fadeFire(VertexConsumer consumer, float r, float g, float b, float a, Operation<VertexConsumer> original) {
        CombatVisualsModule v = sirius$visuals();
        return original.call(consumer, r, g, b, v != null ? a * v.fireAlpha() : a);
    }
    //?}
}
