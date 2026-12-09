package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.alan.gui.theme.Theme;
import net.alan.gui.util.MixinTargets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?} else if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} else {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}

/** Tints every NeoCraft sprite (namespace sirius_ui) with the theme colour; vanilla sprites are untouched. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsThemeMixin {
    @WrapOperation(method = MixinTargets.BLIT_SPRITE_METHOD, at = @At(value = "INVOKE", target = MixinTargets.BLIT_SPRITE_TINTED))
    private void sirius$themeTint(GuiGraphicsExtractor self, /*? if >=26.4 {*//*GuiPipeline*//*?} else {*/RenderPipeline/*?}*/ pipeline, Identifier sprite,
                                  int x, int y, int w, int h, int color, Operation<Void> original) {
        if (color == -1 && "sirius_ui".equals(sprite.getNamespace())) color = Theme.spriteTint();
        original.call(self, pipeline, sprite, x, y, w, h, color);
    }
}
