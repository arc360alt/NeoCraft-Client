package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.ZoomModule;
import net.alan.gui.util.McCompat;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While zooming, the scroll wheel changes the zoom level instead of the selected hotbar slot. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @org.spongepowered.asm.mixin.Shadow private double accumulatedDX;
    @org.spongepowered.asm.mixin.Shadow private double accumulatedDY;

    /** Zoom: slower mouse while zoomed in, in proportion to the zoom. */
    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void sirius$zoomSensitivity(double movementTime, CallbackInfo ci) {
        if (!ClientModules.active("zoom")) return;
        double scale = ClientModules.<ZoomModule>get("zoom").sensitivityScale();
        if (scale == 1.0) return;
        accumulatedDX *= scale;
        accumulatedDY *= scale;
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void sirius$scrollZoom(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (McCompat.getScreen() != null || !ClientModules.active("zoom")) return;
        if (ClientModules.<ZoomModule>get("zoom").scroll(yOffset)) {
            ci.cancel();
        }
    }
}
