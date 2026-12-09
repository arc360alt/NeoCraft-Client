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
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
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

    @ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
            index = 4)
    private int sirius$labelColor(int color) {
        ContainerStyle style = ((ContainerStyleHolder) this).sirius$getContainerStyle();
        return style != null && style.labelColor() != null ? style.labelColor() : color;
    }
}
