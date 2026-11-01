package net.alan.gui.api;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Handle for a HUD element that its own mod keeps drawing (see {@link NeoCraftHudApi#wrap}). Surround the
 * mod's drawing code with {@link #push} and {@link #pop}; NeoCraft then moves and scales it to where the
 * player placed it in the HUD editor.
 *
 * <pre>{@code
 * if (handle.push(graphics)) {
 *     drawMyHud(graphics);
 * }
 * handle.pop(graphics);
 * }</pre>
 */
public interface WrappedHudElement {
    /** Applies the player's offset and scale. Returns false when the player switched the element off: skip drawing. */
    boolean push(GuiGraphicsExtractor graphics);

    /** Undoes {@link #push}. Always call it, even when push returned false. */
    void pop(GuiGraphicsExtractor graphics);

    /** Whether the player has the element switched on. */
    boolean isEnabled();
}
