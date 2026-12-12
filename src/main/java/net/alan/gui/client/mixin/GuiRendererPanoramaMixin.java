package net.alan.gui.client.mixin;

import net.alan.gui.render.screen.CursorPanorama;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Tilts the panorama with the cursor (vanilla always draws it at a fixed 10 degree pitch). */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererPanoramaMixin {
    @Shadow @Final private GuiRenderState renderState;

    @ModifyArg(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/CubeMap;render(FF)V"), index = 0)
    private float sirius$cursorPitch(float pitch) {
        return CursorPanorama.pitchFor(renderState.panoramaRenderState, pitch);
    }
}
