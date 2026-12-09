package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?} else if >=26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} else {
import com.mojang.blaze3d.pipeline.RenderPipeline;
//?}
import net.alan.gui.render.container.ContainerStyle;
import net.alan.gui.render.container.ContainerStyleRenderer;
import net.alan.gui.render.container.ContainerStyles;
import net.alan.gui.util.MixinTargets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the recipe book side panel in the container style instead of the vanilla recipe_book.png. */
@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookComponentMixin {
    @Unique
    private ContainerStyle sirius$style;

    @Inject(method = "initVisuals", at = @At("HEAD"))
    private void sirius$loadStyle(CallbackInfo ci) {
        this.sirius$style = ContainerStyles.byId("recipe_book");
    }

    @WrapOperation(method = /*? if >=26.4 {*//*"extractWidgetRenderState"*//*?} else {*/"extractRenderState"/*?}*/, at = @At(value = "INVOKE", target = MixinTargets.BLIT_TEXTURE))
    private void sirius$styledBackground(GuiGraphicsExtractor graphics, /*? if >=26.4 {*//*GuiPipeline*//*?} else {*/RenderPipeline/*?}*/ pipeline, Identifier texture,
                                         int x, int y, float u, float v, int w, int h, int texW, int texH,
                                         Operation<Void> original) {
        if (sirius$style != null) {
            ContainerStyleRenderer.drawPanel(graphics, sirius$style, x, y, w, h);
        } else {
            original.call(graphics, pipeline, texture, x, y, u, v, w, h, texW, texH);
        }
    }
}
