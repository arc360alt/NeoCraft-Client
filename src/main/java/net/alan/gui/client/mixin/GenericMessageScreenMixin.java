package net.alan.gui.client.mixin;

import net.alan.gui.render.LoadingStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Saving world", "Loading..." and similar message screens. */
@Mixin(GenericMessageScreen.class)
public abstract class GenericMessageScreenMixin extends Screen {
    protected GenericMessageScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void sirius$background(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (LoadingStyle.enabled()) {
            LoadingStyle.background(graphics, width, height);
            ci.cancel();
        }
    }
}
