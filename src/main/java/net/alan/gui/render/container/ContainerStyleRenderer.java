package net.alan.gui.render.container;

import net.alan.gui.client.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.inventory.Slot;

import java.util.List;

public final class ContainerStyleRenderer {
    private ContainerStyleRenderer() {}

    /** Draws the panel sprite and the style's decorations, positioned relative to the panel. */
    public static void drawPanel(GuiGraphicsExtractor graphics, ContainerStyle style, int left, int top, int width, int height) {
        if (style.panel() != null) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, style.panel(), left, top, width, height);
        }
        for (ContainerStyle.Decoration d : style.decorations()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, d.sprite(), left + d.x(), top + d.y(), d.width(), d.height());
        }
    }

    /** Draws the styled panel, decorations and a frame behind every active slot, in place of the vanilla texture. */
    public static void drawBackground(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen, ContainerStyle style) {
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        int left = accessor.sirius$getLeftPos();
        int top = accessor.sirius$getTopPos();

        drawPanel(graphics, style, left, top, accessor.sirius$getImageWidth(), accessor.sirius$getImageHeight());
        if (style.slot() != null) {
            List<Slot> slots = screen.getMenu().slots;
            for (int i = 0; i < slots.size(); i++) {
                Slot slot = slots.get(i);
                if (!slot.isActive()) continue;
                int size = style.largeSlots().contains(i) ? 26 : 18;
                int inset = (size - 16) / 2;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, style.slot(),
                        left + slot.x - inset, top + slot.y - inset, size, size);
            }
        }
    }
}
