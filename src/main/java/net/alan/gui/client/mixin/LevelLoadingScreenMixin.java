package net.alan.gui.client.mixin;

import net.alan.gui.render.LoadingStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.ChunkLoadStatusView;
import net.minecraft.util.Util;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * World generating / loading screen: menu background, logo, framed chunk map and a styled progress bar.
 * Nether / End portal travel keeps vanilla's portal animation.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
    @Shadow private LevelLoadingScreen.Reason reason;
    @Shadow private LevelLoadTracker loadTracker;
    @Shadow private long lastNarration;
    @Shadow @Final private static Component DOWNLOADING_TERRAIN_TEXT;

    @Unique private float sirius$progress;

    protected LevelLoadingScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private boolean sirius$styled() {
        return LoadingStyle.enabled() && reason == LevelLoadingScreen.Reason.OTHER;
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void sirius$background(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (sirius$styled()) {
            LoadingStyle.backgroundOnly(graphics, width, height);
            ci.cancel();
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void sirius$render(GuiGraphicsExtractor g/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = g.mouseX(), mouseY = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        if (!sirius$styled()) return;
        ci.cancel();

        long now = Util.getMillis();
        if (now - lastNarration > 2000L) {
            lastNarration = now;
            triggerImmediateNarration(true);
        }

        int cx = width / 2;
        int cy = height / 2 + 12;
        int top;
        int bottom;
        ChunkLoadStatusView view = loadTracker.statusView();
        if (view != null) {
            int half = view.radius() * 2 + 2;
            LoadingStyle.frame(g, cx - half - 4, cy - half - 4, half * 2 + 8, half * 2 + 8);
            LevelLoadingScreen.extractChunksForRendering(g, cx, cy, 2, 0, view/*? if >=26.4 {*//*, false*//*?}*/);
            top = cy - half - 4;
            bottom = cy + half + 4;
        } else {
            top = cy - 10;
            bottom = cy - 10;
        }

        LoadingStyle.logo(g, width, top);

        int textY = bottom + 8;
        g.centeredText(font, DOWNLOADING_TERRAIN_TEXT, cx, textY, 0xFFE0E4EA);
        if (loadTracker.hasProgress()) {
            sirius$progress += (loadTracker.serverProgress() - sirius$progress) * 0.2F;
            LoadingStyle.progressBar(g, cx - 100, textY + 14, cx + 100, textY + 22, sirius$progress);
        }
    }
}
