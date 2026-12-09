package net.alan.gui.client.mixin;

import net.alan.gui.render.LoadingStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** "Connecting to the server..." screen: menu background, logo, status text and a busy bar, like the loading screens. */
@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin extends Screen {
    @Shadow private Component status;
    @Shadow private long lastNarration;

    protected ConnectScreenMixin(Component title) {
        super(title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (LoadingStyle.enabled()) {
            LoadingStyle.backgroundOnly(graphics, width, height);
        } else {
            super.extractBackground(graphics/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);
        }
    }

    /** Vanilla puts Cancel at a quarter of the height, which overlaps the centred status text on tall windows. */
    @Inject(method = "init", at = @At("TAIL"))
    private void sirius$placeCancel(CallbackInfo ci) {
        if (!LoadingStyle.enabled()) return;
        for (var child : children()) {
            if (child instanceof Button button) {
                button.setY(sirius$textY() + 40);
            }
        }
    }

    @Unique
    private int sirius$textY() {
        return height / 2 - 14;
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void sirius$render(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        if (!LoadingStyle.enabled()) return;
        ci.cancel();

        long now = Util.getMillis();
        if (now - lastNarration > 2000L) {
            lastNarration = now;
            minecraft.getNarrator().saySystemNow(Component.translatable("narrator.joining"));
        }

        int cx = width / 2;
        int textY = sirius$textY();
        LoadingStyle.logo(g, width, textY - 6);
        g.centeredText(font, status, cx, textY, 0xFFE0E4EA);
        LoadingStyle.busyBar(g, cx - 100, textY + 14, cx + 100, textY + 22, now);

        // Vanilla's Cancel button and any widgets other mods add
        super.extractRenderState(g/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);
    }
}
