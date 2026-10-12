package net.alan.gui.registry;

import net.alan.gui.Config;
import net.alan.gui.client.mixin.JoinMultiplayerScreenAccessor;
import net.alan.gui.client.mixin.SelectWorldScreenAccessor;
import net.alan.gui.data.source.DataPackBridge;
import net.alan.gui.data.source.GameRulesBridge;
import net.alan.gui.screen.JsonScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * Swaps vanilla screens that have a JSON replacement in register.json, so the custom layouts are
 * used no matter which vanilla button or flow opened them.
 */
public final class ScreenRedirects {
    private ScreenRedirects() {}

    private static Optional<Identifier> layoutFor(String screenId) {
        if (!Config.ENABLE_CUSTOM_UI.get()) {
            return Optional.empty();
        }
        if (!JsonScreenRegistry.isLoaded()) {
            JsonScreenRegistry.load(Minecraft.getInstance().getResourceManager());
        }
        return JsonScreenRegistry.getLayoutId(screenId);
    }

    /** Called with every screen about to be shown; returns the screen to show instead. */
    public static Screen redirect(Screen screen) {
        // Exact class check so mods that subclass the vanilla screen keep their own version
        if (screen != null && screen.getClass() == JoinMultiplayerScreen.class) {
            Optional<Identifier> layout = layoutFor("multiplayer");
            if (layout.isPresent()) {
                Screen parent = ((JoinMultiplayerScreenAccessor) screen).sirius$getLastScreen();
                return new JsonScreen(parent, layout.get());
            }
        }
        if (screen != null && screen.getClass() == SelectWorldScreen.class) {
            Optional<Identifier> layout = layoutFor("world_select");
            if (layout.isPresent()) {
                Screen parent = ((SelectWorldScreenAccessor) screen).sirius$getLastScreen();
                return new JsonScreen(parent, layout.get());
            }
        }
        return screen;
    }

    /**
     * Opens the JSON create-world screen in place of vanilla's. Returns false when it is disabled
     * or missing, in which case vanilla's screen should open.
     */
    public static boolean openCreateWorld(Screen parent, Runnable onClose) {
        Optional<Identifier> layout = layoutFor("create_world");
        if (layout.isEmpty()) {
            return false;
        }
        GameRulesBridge.reset();
        DataPackBridge.initialize();
        net.alan.gui.util.McCompat.setScreen(new JsonScreen(parent, layout.get(), onClose));
        return true;
    }
}
