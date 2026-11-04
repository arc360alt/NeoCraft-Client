package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.ItemPhysicsModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Item physics (lite). Vanilla lifts a dropped item by {@code bob + (-minY + 1/16)}, spins it around Y,
 * then draws it. With the module on, the bob is zeroed, the spin is frozen at a per-item angle, and
 * just before drawing the item is lowered onto the ground and (for flat items) tipped onto its side.
 */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
    private static final float FLAT_DEPTH = 0.0625F;

    private static ItemPhysicsModule sirius$physics() {
        return ClientModules.active("item_physics") ? ClientModules.get("item_physics") : null;
    }

    private static boolean sirius$applies(ItemPhysicsModule m, AABB box) {
        return box.getZsize() <= FLAT_DEPTH ? m.flatItems.get() : m.stillBlocks.get();
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(D)F"))
    private float sirius$noBob(double angle, Operation<Float> original, ItemEntityRenderState state) {
        ItemPhysicsModule m = sirius$physics();
        // sin = -1 makes vanilla's bob (sin * 0.1 + 0.1) zero
        return m != null && sirius$applies(m, state.item.getModelBoundingBox()) ? -1F : original.call(angle);
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
    private float sirius$noSpin(float age, float bobOffset, Operation<Float> original, ItemEntityRenderState state) {
        ItemPhysicsModule m = sirius$physics();
        // Each item keeps the random angle it was dropped with
        return m != null && sirius$applies(m, state.item.getModelBoundingBox()) ? bobOffset : original.call(age, bobOffset);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V"))
    private void sirius$layDown(ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                                CameraRenderState camera, CallbackInfo ci) {
        ItemPhysicsModule m = sirius$physics();
        AABB box = state.item.getModelBoundingBox();
        if (m == null || !sirius$applies(m, box)) return;
        // Undo vanilla's hover height (-minY + 1/16) so the item rests on the ground
        float vanillaLift = (float) -box.minY + 0.0625F;
        if (box.getZsize() <= FLAT_DEPTH) {
            // Flat items: tip onto their face, sitting just above the ground (stacks pile up along the old depth axis)
            float rest = (float) box.getZsize() * Math.max(1, state.count) * 0.75F + 0.01F;
            poseStack.translate(0, -vanillaLift + rest, 0);
            poseStack.mulPose(new Matrix4f().rotationX(Mth.HALF_PI));
        } else {
            poseStack.translate(0, -0.0625F + 0.001F, 0);
        }
    }
}
