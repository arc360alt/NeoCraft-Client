package net.alan.gui.client.mixin;

import net.alan.gui.render.LoadingStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.GenericWaitingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Loading-type screens that use Screen's default background (progress, connecting, waiting). */
@Mixin(Screen.class)
public abstract class ScreenBackgroundMixin {
    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void sirius$loadingBackground(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        Object self = this;
        if ((self instanceof ProgressScreen || self instanceof ConnectScreen || self instanceof GenericWaitingScreen)
                && LoadingStyle.enabled()) {
            Screen screen = (Screen) self;
            LoadingStyle.background(graphics, screen.width, screen.height);
            ci.cancel();
        }
    }
}
