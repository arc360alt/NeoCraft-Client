package net.alan.gui.client.mixin;

import net.alan.gui.items.ItemsOverlay;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.CharacterEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Typed characters go to the All The Items search box before the screen (Fabric's char event isn't in every version). */
@Mixin(KeyboardHandler.class)
public abstract class ItemsOverlayCharMixin {
    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void sirius$typeInItemSearch(long window, CharacterEvent event, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (window == mc.getWindow().handle() && net.alan.gui.util.McCompat.getScreen() != null && ItemsOverlay.charTyped(net.alan.gui.util.McCompat.getScreen(), event)) ci.cancel();
    }
}
