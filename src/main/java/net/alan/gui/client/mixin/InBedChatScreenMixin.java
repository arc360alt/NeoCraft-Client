package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.alan.gui.Config;
import net.alan.gui.widget.SiriusButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.InBedChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Swaps the "Leave Bed" button for a SIRIUS Ui styled one (same position, same action). */
@Mixin(InBedChatScreen.class)
public abstract class InBedChatScreenMixin {
    @WrapOperation(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/Button$Builder;build()Lnet/minecraft/client/gui/components/Button;"))
    private Button sirius$styledLeaveBedButton(Button.Builder builder, Operation<Button> original) {
        Button vanilla = original.call(builder);
        return Config.ENABLE_CUSTOM_UI.get() ? new SiriusButton(vanilla) : vanilla;
    }
}
