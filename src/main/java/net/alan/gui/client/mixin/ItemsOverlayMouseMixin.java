package net.alan.gui.client.mixin;

import net.alan.gui.items.ItemsOverlay;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * While the mouse is over the All The Items panel, or its recipe window is open, the screen underneath is
 * drawn as if the mouse were elsewhere, so its slots don't highlight or show tooltips through the overlay.
 */
@Mixin(Screen.class)
public abstract class ItemsOverlayMouseMixin {
    @ModifyVariable(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int sirius$maskMouseX(int mouseX) {
        return ItemsOverlay.capturesMouse((Screen) (Object) this) ? -10000 : mouseX;
    }

    @ModifyVariable(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int sirius$maskMouseY(int mouseY) {
        return ItemsOverlay.capturesMouse((Screen) (Object) this) ? -10000 : mouseY;
    }
}
