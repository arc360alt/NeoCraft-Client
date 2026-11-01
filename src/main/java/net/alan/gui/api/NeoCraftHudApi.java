package net.alan.gui.api;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.VanillaElementModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Public API for putting other mods' HUD elements into the NeoCraft HUD editor. Client side only.
 *
 * <p>Two ways in:
 * <ul>
 *   <li>{@link #register(HudElement)}: NeoCraft draws the element (you supply size and a render method).</li>
 *   <li>{@link #wrap}: the element keeps being drawn by its own code; you wrap that code with the returned
 *   handle's push/pop so the player's position and scale are applied.</li>
 * </ul>
 * Call these from a {@link NeoCraftHudEntrypoint}, or any time later on the client thread.
 */
public final class NeoCraftHudApi {
    private NeoCraftHudApi() {}

    /** Adds an element that NeoCraft draws. */
    public static void register(HudElement element) {
        ClientModules.registerExternal(new ManagedModule(element));
    }

    /**
     * Adds an element that its own code draws.
     *
     * @param id            unique, namespaced id, e.g. {@code "mymod:minimap"}
     * @param name          translation key or plain text shown in the editor and client menu
     * @param defaultBounds where the element is drawn when not moved, as {x, y, width, height} in GUI pixels
     *                      for the given screen size
     */
    public static WrappedHudElement wrap(String id, String name, DefaultBounds defaultBounds) {
        WrappedModule module = new WrappedModule(id, name, defaultBounds);
        ClientModules.registerExternal(module);
        // If the id was taken, hand back the module already registered under it
        HudModule registered = ClientModules.get(id);
        return registered instanceof WrappedModule w ? w : module;
    }

    @FunctionalInterface
    public interface DefaultBounds {
        int[] get(int screenWidth, int screenHeight);
    }

    private static final class ManagedModule extends HudModule {
        private final HudElement element;

        ManagedModule(HudElement element) {
            super(element.id(), Category.HUD, element.enabledByDefault(), element.defaultX(), element.defaultY());
            this.element = element;
        }

        @Override public String nameKey() { return element.name(); }
        @Override public String descriptionKey() { return element.name(); }
        @Override public void tick() { element.tick(); }

        @Override
        public void render(GuiGraphicsExtractor graphics, float delta, boolean preview) {
            width = Math.max(1, element.width());
            height = Math.max(1, element.height());
            element.render(graphics, delta, preview);
        }
    }

    private static final class WrappedModule extends VanillaElementModule implements WrappedHudElement {
        private final String name;
        private final DefaultBounds defaultBounds;

        WrappedModule(String id, String name, DefaultBounds defaultBounds) {
            super(id, true);
            this.name = name;
            this.defaultBounds = defaultBounds;
        }

        @Override public String nameKey() { return name; }
        @Override public String descriptionKey() { return name; }
        @Override protected int[] defaultBounds(int w, int h) { return defaultBounds.get(w, h); }

        @Override
        public boolean push(GuiGraphicsExtractor graphics) {
            // With the client features switched off, leave the element exactly as its mod draws it
            if (!net.alan.gui.Config.ENABLE_CUSTOM_UI.get()) return true;
            return super.push(graphics);
        }
    }
}
