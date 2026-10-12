package net.alan.gui.client.mixin;

import net.alan.gui.registry.ScreenRedirects;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {
    /**
     * Vanilla's "Create New World" (world list button, or opening an empty world list) goes through
     * here; open the JSON create-world screen instead, closing the same way vanilla's would.
     */
    @Inject(method = "openFresh(Lnet/minecraft/client/Minecraft;Ljava/lang/Runnable;)V", at = @At("HEAD"), cancellable = true)
    private static void sirius$openJsonCreateWorld(Minecraft minecraft, Runnable onClose, CallbackInfo ci) {
        if (ScreenRedirects.openCreateWorld(McCompat.getScreen(), onClose)) {
            ci.cancel();
        }
    }
}
