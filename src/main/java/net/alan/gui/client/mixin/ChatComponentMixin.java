package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.ChatModule;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Chat module: timestamps, name highlight, and stacking repeated lines into one "(xN)" line. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow protected abstract void refreshTrimmedMessages();

    /** Text of the last message as it arrived, before decorating. */
    @Unique private String sirius$lastRaw;
    /** The decorated component we produced for it, to check it is still the newest line. */
    @Unique private Component sirius$lastShown;
    @Unique private int sirius$repeat = 1;

    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private Component sirius$decorate(Component message) {
        if (!ClientModules.active("chat")) return message;
        ChatModule chat = ClientModules.get("chat");
        String raw = message.getString();
        int repeat = 1;
        if (chat.stack.get() && raw.equals(sirius$lastRaw) && !allMessages.isEmpty()
                && allMessages.get(0).content() == sirius$lastShown) {
            // Same line again: drop the previous copy and show one line with a counter
            allMessages.remove(0);
            refreshTrimmedMessages();
            repeat = sirius$repeat + 1;
        }
        Component shown = chat.decorate(message, repeat);
        sirius$lastRaw = raw;
        sirius$lastShown = shown;
        sirius$repeat = repeat;
        return shown;
    }
}
