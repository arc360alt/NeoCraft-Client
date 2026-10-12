package net.alan.gui.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.hud.Trackers;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Counts attack/use presses and tracks held keys for the CPS and keystrokes modules. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Inject(method = "click", at = @At("HEAD"))
    private static void sirius$countClick(InputConstants.Key key, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null || net.alan.gui.util.McCompat.getScreen() != null) return;
        if (key.equals(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack))) Trackers.leftClick();
        else if (key.equals(KeyMappingHelper.getBoundKeyOf(mc.options.keyUse))) Trackers.rightClick();
    }

    @Inject(method = "set", at = @At("HEAD"))
    private static void sirius$trackHeld(InputConstants.Key key, boolean down, CallbackInfo ci) {
        Trackers.setKeyHeld(key, down);
    }

    @Inject(method = "releaseAll", at = @At("HEAD"))
    private static void sirius$releaseHeld(CallbackInfo ci) {
        Trackers.releaseAllKeys();
    }
}
