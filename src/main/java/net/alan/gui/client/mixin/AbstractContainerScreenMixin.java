package net.alan.gui.client.mixin;

import net.alan.gui.render.container.ContainerStyle;
import net.alan.gui.render.container.ContainerStyleHolder;
import net.alan.gui.render.container.ContainerStyles;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin implements ContainerStyleHolder {
    @Unique
    private ContainerStyle sirius$containerStyle;

    // Re-read on every open so resource pack reloads (F3+T) take effect
    @Inject(method = "init", at = @At("TAIL"))
    private void sirius$loadContainerStyle(CallbackInfo ci) {
        this.sirius$containerStyle = ContainerStyles.forScreen((AbstractContainerScreen<?>) (Object) this);
    }

    @Override
    public ContainerStyle sirius$getContainerStyle() {
        return sirius$containerStyle;
    }

    @ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
            index = 4)
    private int sirius$labelColor(int color) {
        return sirius$containerStyle != null && sirius$containerStyle.labelColor() != null
                ? sirius$containerStyle.labelColor() : color;
    }
}
