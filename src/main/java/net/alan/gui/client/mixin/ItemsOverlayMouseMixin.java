package net.alan.gui.client.mixin;

import net.alan.gui.items.ItemsOverlay;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
//? if >=26.4 {
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
//?}

/**
 * While the mouse is over the All The Items panel, or its recipe window is open, the screen underneath is
 * drawn as if the mouse were elsewhere, so its slots don't highlight or show tooltips through the overlay.
 * (The overlay itself is drawn afterwards, by Fabric's afterExtract event, so it still sees the mouse.)
 */
@Mixin(Screen.class)
public abstract class ItemsOverlayMouseMixin {
    //? if >=26.4 {
    /*// 26.4 carries the mouse in the graphics, which can draw a pass without it
    @WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")
    private void sirius$maskMouse(GuiGraphicsExtractor graphics, Operation<Void> original) {
        if (ItemsOverlay.capturesMouse((Screen) (Object) this)) {
            graphics.extractWithoutMouse(() -> original.call(graphics));
        } else {
            original.call(graphics);
        }
    }
    *///?} else {
    @ModifyVariable(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int sirius$maskMouseX(int mouseX) {
        return ItemsOverlay.capturesMouse((Screen) (Object) this) ? -10000 : mouseX;
    }

    @ModifyVariable(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int sirius$maskMouseY(int mouseY) {
        return ItemsOverlay.capturesMouse((Screen) (Object) this) ? -10000 : mouseY;
    }
    //?}
}
