package net.alan.gui.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.InventorySearchModule;
import net.alan.gui.theme.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Inventory search: a search box above container screens, dimming slots that don't match. */
@Mixin(AbstractContainerScreen.class)
public abstract class InventorySearchMixin extends Screen {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow @Final protected int imageWidth;

    @Unique private EditBox sirius$search;

    protected InventorySearchMixin(Component title) {
        super(title);
    }

    @Unique
    private static InventorySearchModule sirius$module() {
        return ClientModules.active("inventory_search") ? ClientModules.get("inventory_search") : null;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void sirius$addSearch(CallbackInfo ci) {
        InventorySearchModule module = sirius$module();
        // Creative has its own search; don't stack a second one on top
        if (module == null || (Object) this instanceof CreativeModeInventoryScreen) {
            sirius$search = null;
            return;
        }
        String previous = sirius$search != null ? sirius$search.getValue() : module.keepQuery.get() ? module.lastQuery : "";
        sirius$search = new EditBox(font, 0, 0, 90, 12, Component.translatable("sirius_ui.inventory_search.hint"));
        sirius$search.setMaxLength(50);
        sirius$search.setHint(Component.translatable("sirius_ui.inventory_search.hint"));
        sirius$search.setValue(previous);
        sirius$place();
        addRenderableWidget(sirius$search);
    }

    /** Above the container's top-right corner; follows it when the recipe book moves the screen. */
    @Unique
    private void sirius$place() {
        int w = Math.min(90, imageWidth - 8);
        int y = topPos - 15;
        if (y < 2) y = 2;
        sirius$search.setRectangle(w, 12, leftPos + imageWidth - w, y);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void sirius$follow(GuiGraphicsExtractor g/*? if <26.4 {*/, int mx, int my, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mx = g.mouseX(), my = g.mouseY(); float delta = g.partialTicks();*//*?}*/
        if (sirius$search != null) sirius$place();
    }

    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void sirius$dimSlots(GuiGraphicsExtractor g/*? if <26.4 {*/, int mx, int my/*?}*/, CallbackInfo ci) {
        if (sirius$search == null) return;
        String query = sirius$search.getValue();
        if (query.isBlank()) return;
        InventorySearchModule module = sirius$module();
        boolean dimEmpty = module == null || module.dimEmpty.get();
        g.nextStratum();
        int accent = 0xFF000000 | (Theme.accent() & 0xFFFFFF);
        // Slots were drawn relative to the container before 26.4, in screen space since
        //? if >=26.4 {
        /*int ox = leftPos, oy = topPos;
        *///?} else {
        int ox = 0, oy = 0;
        //?}
        for (Slot slot : menu.slots) {
            if (!slot.isActive()) continue;
            boolean has = slot.hasItem();
            if (has && InventorySearchModule.matches(slot.getItem(), query)) {
                int x = ox + slot.x, y = oy + slot.y;
                g.fill(x - 1, y - 1, x + 17, y, accent);
                g.fill(x - 1, y + 16, x + 17, y + 17, accent);
                g.fill(x - 1, y, x, y + 16, accent);
                g.fill(x + 16, y, x + 17, y + 16, accent);
            } else if (has || dimEmpty) {
                g.fill(ox + slot.x, oy + slot.y, ox + slot.x + 16, oy + slot.y + 16, 0xB0101010);
            }
        }
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void sirius$typeInSearch(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (sirius$search == null) return;
        if (sirius$search.isFocused()) {
            // Typing in the box must not close the screen (E) or swap hotbar slots (1-9)
            if (event.key() == InputConstants.KEY_ESCAPE || event.key() == InputConstants.KEY_RETURN) {
                sirius$search.setFocused(false);
                setFocused(null);
            } else {
                sirius$search.keyPressed(event);
            }
            cir.setReturnValue(true);
        } else if (event.key() == InputConstants.KEY_F && event.hasControlDownWithQuirk()) {
            setFocused(sirius$search);
            sirius$search.setFocused(true);
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void sirius$rememberQuery(CallbackInfo ci) {
        InventorySearchModule module = sirius$module();
        if (module != null && sirius$search != null) module.lastQuery = sirius$search.getValue();
    }
}
