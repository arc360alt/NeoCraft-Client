package net.alan.gui.client.mixin;

import net.alan.gui.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.InBedChatScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bedrock-style "Sleeping through this night" text in the middle of the screen while in bed. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void sirius$sleepingText(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (!((Object) this instanceof InBedChatScreen) || !Config.ENABLE_CUSTOM_UI.get()) return;
        Minecraft mc = Minecraft.getInstance();
        Component text = Component.translatable("sirius_ui.sleeping.through_night");
        float scale = 2.0F;
        // Gentle pulse so it reads as "in progress"
        float alpha = 0.75F + 0.25F * (float) Math.sin((System.currentTimeMillis() % 3000L) / 3000.0 * Math.PI * 2);
        int color = ((int) (alpha * 255) << 24) | 0xE0E4EA;
        graphics.pose().pushMatrix();
        graphics.pose().translate(graphics.guiWidth() / 2.0F, graphics.guiHeight() / 2.0F - mc.font.lineHeight * scale);
        graphics.pose().scale(scale, scale);
        graphics.text(mc.font, text, -mc.font.width(text) / 2, 0, color, true);
        graphics.pose().popMatrix();
    }
}
