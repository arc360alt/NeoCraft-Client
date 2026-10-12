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
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void sirius$scrollZoom(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (McCompat.getScreen() != null || !ClientModules.active("zoom")) return;
        if (ClientModules.<ZoomModule>get("zoom").scroll(yOffset)) {
            ci.cancel();
        }
    }
}
