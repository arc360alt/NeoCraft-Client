package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.VanillaElementModule;
import net.alan.gui.hud.module.CrosshairModule;
import net.alan.gui.hud.module.PotionsModule;
//? if <26.4 {
import net.minecraft.client.DeltaTracker;
//?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the client HUD modules and lets the vanilla HUD parts be moved, scaled or hidden.
 * The HUD class was renamed from Gui to Hud in 26.2; the methods are the same.
 */
//? if >=26.2 {
/*@Mixin(net.minecraft.client.gui.Hud.class)
*///?} else {
@Mixin(net.minecraft.client.gui.Gui.class)
//?}
public abstract class HudMixin {
    // 26.4 dropped the DeltaTracker from every HUD method; the frame's partial tick lives in the graphics
    //? if >=26.4 {
    /*@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V", at = @At("TAIL"))
    *///?} else {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V", at = @At("TAIL"))
    //?}
    private void sirius$drawModules(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) {
        ClientModules.render(graphics, /*? if >=26.4 {*//*graphics.partialTicks()*//*?} else {*/deltaTracker.getGameTimeDeltaPartialTick(false)/*?}*/);
    }

    /** Chat module: keep the chat when leaving a world or server instead of clearing it. */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = "onDisconnected", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/ChatComponent;clearMessages(Z)V"))
    private void sirius$keepChat(net.minecraft.client.gui.components.ChatComponent chat, boolean clearSent,
                                 com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> original) {
        if (ClientModules.active("chat") && ClientModules.<net.alan.gui.hud.module.ChatModule>get("chat").keepHistory.get()) return;
        original.call(chat, clearSent);
    }

    // ---- movable vanilla elements ----

    private static void sirius$push(String id, GuiGraphicsExtractor graphics, CallbackInfo ci) {
        VanillaElementModule element = ClientModules.get(id);
        if (element != null && net.alan.gui.Config.ENABLE_CUSTOM_UI.get() && !element.push(graphics)) ci.cancel();
    }

    private static void sirius$pop(String id, GuiGraphicsExtractor graphics) {
        VanillaElementModule element = ClientModules.get(id);
        if (element != null) element.pop(graphics);
    }

    @Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"), cancellable = true)
    private void sirius$hotbarPush(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$push("hotbar", graphics, ci); }

    @Inject(method = "extractHotbarAndDecorations", at = @At("RETURN"))
    private void sirius$hotbarPop(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$pop("hotbar", graphics); }

    @Inject(method = "extractScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void sirius$scoreboardPush(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$push("scoreboard", graphics, ci); }

    @Inject(method = "extractScoreboardSidebar", at = @At("RETURN"))
    private void sirius$scoreboardPop(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$pop("scoreboard", graphics); }

    @Inject(method = "extractOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void sirius$actionBarPush(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$push("action_bar", graphics, ci); }

    @Inject(method = "extractOverlayMessage", at = @At("RETURN"))
    private void sirius$actionBarPop(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$pop("action_bar", graphics); }

    @Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true)
    private void sirius$bossBarPush(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$push("boss_bar", graphics, ci); }

    @Inject(method = "extractBossOverlay", at = @At("RETURN"))
    private void sirius$bossBarPop(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) { sirius$pop("boss_bar", graphics); }

    // ---- replaced vanilla elements ----

    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void sirius$customCrosshair(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) {
        if (!ClientModules.active("crosshair")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.getCameraType().isFirstPerson() && mc.player != null && !mc.player.isSpectator()) {
            ClientModules.<CrosshairModule>get("crosshair").draw(graphics);
        }
        ci.cancel();
    }

    @Inject(method = "extractFood", at = @At("TAIL"))
    private void sirius$saturation(GuiGraphicsExtractor graphics, net.minecraft.world.entity.player.Player player, int top, int xRight, CallbackInfo ci) {
        if (ClientModules.active("saturation")) {
            ClientModules.<net.alan.gui.hud.module.SaturationModule>get("saturation").drawOnFoodBar(graphics, player, top, xRight);
        }
    }

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
    private void sirius$hideVanillaEffects(GuiGraphicsExtractor graphics/*? if <26.4 {*/, DeltaTracker deltaTracker/*?}*/, CallbackInfo ci) {
        if (ClientModules.active("potions") && ClientModules.<PotionsModule>get("potions").hideVanilla.get()) {
            ci.cancel();
        }
    }
}
