package net.alan.gui.client.mixin;

import net.alan.gui.registry.ScreenRedirects;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Screen switching moved from Minecraft to Gui in 26.2. */
//? if >=26.2 {
/*@Mixin(net.minecraft.client.gui.Gui.class)
*///?} else {
@Mixin(net.minecraft.client.Minecraft.class)
//?}
public abstract class SetScreenMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen sirius$redirectScreen(Screen screen) {
        return ScreenRedirects.redirect(screen);
    }
}
