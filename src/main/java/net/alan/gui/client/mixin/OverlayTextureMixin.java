package net.alan.gui.client.mixin;

import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The hurt tint of entities lives in the top half of this 16x16 texture; the hit colour setting rewrites it. */
@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin {
    @Shadow @Final private DynamicTexture texture;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void sirius$remember(CallbackInfo ci) {
        net.alan.gui.render.HitColor.setTexture(texture);
    }
}
