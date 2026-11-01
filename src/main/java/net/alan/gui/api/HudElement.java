package net.alan.gui.api;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A HUD element that NeoCraft draws for you. It gets a place in the HUD editor (drag, scale, multi-select),
 * an on/off card in the client menu, and its position is saved with the other modules.
 */
public interface HudElement {
    /** Unique id, namespaced with your mod id, e.g. {@code "mymod:mana_bar"}. Used as the save key. */
    String id();

    /** Display name: a translation key, or plain text. */
    String name();

    /** Current size in unscaled GUI pixels. May change between frames. */
    int width();

    int height();

    /**
     * Draws the element with its top-left corner at (0, 0); NeoCraft has already translated and scaled the
     * pose. {@code preview} is true in the HUD editor, where you should draw sample content if there is
     * nothing live to show (e.g. on the title screen).
     */
    void render(GuiGraphicsExtractor graphics, float delta, boolean preview);

    /** Default position as a fraction of the free space: 0 = left/top edge, 1 = right/bottom edge. */
    default float defaultX() { return 0.5F; }

    default float defaultY() { return 0.5F; }

    /** Whether the element starts switched on for new players. */
    default boolean enabledByDefault() { return true; }

    /** Called every client tick while the element is switched on. */
    default void tick() {}
}
