package net.alan.gui.client.mixin;

import net.alan.gui.util.MixinTargets;
import net.alan.gui.render.CornerLogo;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the corner logo to screens (see CornerLogo for which), drawn above their contents but below tooltips. */
@Mixin(Screen.class)
public abstract class ScreenCornerLogoMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements" + MixinTargets.DEFERRED_ARGS))
    private void sirius$drawCornerLogo(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        CornerLogo.render(graphics, (Screen) (Object) this);
    }
}
