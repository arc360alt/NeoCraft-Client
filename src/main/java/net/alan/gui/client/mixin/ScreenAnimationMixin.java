package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.MenuAnimationsModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opening animation for menus: wraps the content (not the background) of each frame while it plays. */
@Mixin(Screen.class)
public abstract class ScreenAnimationMixin {
    @Unique
    private long sirius$openedAt;
    // While a container's background is animated, the shared dimmed backdrop is drawn without the transform
    @Unique
    private static boolean sirius$backdropUntransformed;

    @Inject(method = "added", at = @At("HEAD"))
    private void sirius$markOpened(CallbackInfo ci) {
        sirius$openedAt = System.currentTimeMillis();
    }

    @Unique
    private float sirius$progress(MenuAnimationsModule anim) {
        return anim != null && sirius$openedAt != 0 && anim.appliesTo((Screen) (Object) this) ? anim.progress(sirius$openedAt) : 1;
    }

    /** Container screens (inventory, chests...) draw their panel in the background step, so it moves too. */
    @WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void sirius$animateBackground(Screen self, GuiGraphicsExtractor g, int mx, int my, float delta, Operation<Void> original) {
        MenuAnimationsModule anim = ClientModules.active("menu_animations") ? ClientModules.get("menu_animations") : null;
        float p = sirius$progress(anim);
        if (p >= 1 || !(self instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)) {
            original.call(self, g, mx, my, delta);
            return;
        }
        anim.beginBackground(g, p);
        sirius$backdropUntransformed = true;
        try {
            original.call(self, g, mx, my, delta);
        } finally {
            sirius$backdropUntransformed = false;
            anim.endBackground(g);
        }
    }

    @Inject(method = "extractBackground", at = @At("HEAD"))
    private void sirius$backdropHead(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
        if (sirius$backdropUntransformed) {
            g.pose().pushMatrix();
            g.pose().identity();
        }
    }

    @Inject(method = "extractBackground", at = @At("RETURN"))
    private void sirius$backdropReturn(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
        if (sirius$backdropUntransformed) g.pose().popMatrix();
    }

    @WrapOperation(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void sirius$animate(Screen self, GuiGraphicsExtractor g, int mx, int my, float delta, Operation<Void> original) {
        MenuAnimationsModule anim = ClientModules.active("menu_animations") ? ClientModules.get("menu_animations") : null;
        float p = sirius$progress(anim);
        if (p >= 1) {
            original.call(self, g, mx, my, delta);
            return;
        }
        anim.begin(g, p);
        original.call(self, g, mx, my, delta);
        anim.end(g, p);
    }
}
