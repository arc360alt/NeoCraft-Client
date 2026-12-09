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
import net.alan.gui.util.MixinTargets;
import net.alan.gui.render.container.ContainerStyleHolder;
import net.alan.gui.render.container.ContainerStyleRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Covers the furnace, blast furnace and smoker. */
@Mixin(AbstractFurnaceScreen.class)
public abstract class AbstractFurnaceScreenMixin {
    @Shadow
    @Final
    private Identifier litProgressSprite;

    @WrapOperation(method = "extractBackground", at = @At(value = "INVOKE", target = MixinTargets.BLIT_TEXTURE))
    private void sirius$styledBackground(GuiGraphicsExtractor graphics, /*? if >=26.4 {*//*GuiPipeline*//*?} else {*/RenderPipeline/*?}*/ pipeline, Identifier texture,
                                         int x, int y, float u, float v, int w, int h, int texW, int texH,
                                         Operation<Void> original) {
        ContainerStyle style = ((ContainerStyleHolder) this).sirius$getContainerStyle();
        if (style != null) {
            ContainerStyleRenderer.drawBackground(graphics, (AbstractContainerScreen<?>) (Object) this, style);
        } else {
            original.call(graphics, pipeline, texture, x, y, u, v, w, h, texW, texH);
        }
    }

    // Swaps the fuel flame and smelting arrow sprites; the partial-fill logic stays vanilla's
    @ModifyArg(method = "extractBackground", at = @At(value = "INVOKE", target = MixinTargets.BLIT_SPRITE_REGION),
            index = 1)
    private Identifier sirius$progressSprite(Identifier sprite) {
        ContainerStyle style = ((ContainerStyleHolder) this).sirius$getContainerStyle();
        if (style == null) return sprite;
        Identifier replacement = sprite.equals(litProgressSprite) ? style.litProgressSprite() : style.burnProgressSprite();
        return replacement != null ? replacement : sprite;
    }
}
