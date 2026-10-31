package net.alan.gui.registry;

import net.alan.gui.util.McCompat;
import com.mojang.realmsclient.RealmsMainScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.alan.gui.data.source.PackDataSource;
import net.alan.gui.screen.JsonScreen;
import net.alan.gui.screen.PackSelectionScreenWrapper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.*;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.gui.screens.telemetry.TelemetryInfoScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public class ScreenRegistry {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScreenRegistry.class);
    private static final Map<String, Function<Screen, Screen>> REGISTRY = new HashMap<>();

    static {
        // Mixin-replaced screens ??layout paths are defined in register.json
        register("titleScreen", parent -> new JsonScreen(parent,
                JsonScreenRegistry.getLayoutId("titleScreen")
                        .orElse(Identifier.fromNamespaceAndPath("sirius_ui", "screens/title_screen.json"))));
        register("pauseScreen", parent -> new JsonScreen(parent,
                JsonScreenRegistry.getLayoutId("pauseScreen")
                        .orElse(Identifier.fromNamespaceAndPath("sirius_ui", "screens/pause_screen.json"))));
        register("deathScreen", parent -> new JsonScreen(parent,
                JsonScreenRegistry.getLayoutId("deathScreen")
                        .orElse(Identifier.fromNamespaceAndPath("sirius_ui", "screens/death_screen.json"))));

        register("world_select", parent -> new SelectWorldScreen(parent));
        register("multiplayer", parent -> new JoinMultiplayerScreen(parent));
        register("realms", parent -> new RealmsMainScreen(parent));
        register("options", McCompat::optionsScreen);
        register("video_settings", parent -> new VideoSettingsScreen(parent, Minecraft.getInstance(), Minecraft.getInstance().options));
        register("sound_settings", parent -> new SoundOptionsScreen(parent, Minecraft.getInstance().options));
        register("keybinds", parent -> new KeyBindsScreen(parent, Minecraft.getInstance().options));
        register("chat_settings", parent -> new ChatOptionsScreen(parent, Minecraft.getInstance().options));
        register("accessibility", parent -> new AccessibilityOptionsScreen(parent, Minecraft.getInstance().options));
        register("language", parent -> new LanguageSelectScreen(
                parent,
                Minecraft.getInstance().options,
                Minecraft.getInstance().getLanguageManager()
        ));
        register("controls", parent -> new ControlsScreen(parent, Minecraft.getInstance().options));
        register("skin_customization", parent -> new SkinCustomizationScreen(parent, Minecraft.getInstance().options));
        register("telemetry", parent -> new TelemetryInfoScreen(parent, Minecraft.getInstance().options));
        register("credits", parent -> new CreditsAndAttributionScreen(parent));
        register("player_social", parent -> new SocialInteractionsScreen());
        register("advancements", parent -> new AdvancementsScreen(Minecraft.getInstance().player.connection.getAdvancements(), parent));
        register("stats", parent -> new StatsScreen(parent, Minecraft.getInstance().player.getStats()));
        register("share_to_lan", McCompat::shareWorldScreen);

        register("vanilla_resource_packs", parent -> {
            Minecraft mc = Minecraft.getInstance();
            // Drop the JSON pack list's cached model so it picks up changes made in vanilla's screen
            PackDataSource.unregister("resource_packs");
            return new PackSelectionScreenWrapper(parent, mc.getResourcePackRepository(),
                    mc.options::updateResourcePacks, mc.getResourcePackDirectory(),
                    Component.translatable("resourcePack.title"));
        });

        register("client_settings", net.alan.gui.hud.screen.ClientSettingsScreen::new);
        register("hud_editor", net.alan.gui.hud.screen.HudEditorScreen::new);
        register("screenshots", net.alan.gui.screenshot.ScreenshotManagerScreen::new);

        register("sodium_settings", parent -> {
            // Sodium's own video settings; called by reflection so Sodium stays optional
            try {
                Class<?> sodiumScreen = Class.forName("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen");
                return (Screen) sodiumScreen.getMethod("createScreen", Screen.class).invoke(null, parent);
            } catch (Exception e) {
                LOGGER.error("Failed to open Sodium settings", e);
                return null;
            }
        });

        register("mods_list", parent -> {
            // Fabric has no built-in mod list; use Mod Menu's screen when it is installed
            if (!FabricLoader.getInstance().isModLoaded("modmenu")) {
                LOGGER.warn("Mod list requested but Mod Menu is not installed");
                SystemToast.addOrUpdate(McCompat.toastManager(), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
                        Component.translatable("sirius_ui.toast.modmenu_missing.title"),
                        Component.translatable("sirius_ui.toast.modmenu_missing.description"));
                return null;
            }
            try {
                Class<?> modsScreenClass = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
                return (Screen) modsScreenClass.getConstructor(Screen.class).newInstance(parent);
            } catch (Exception e) {
                LOGGER.error("Failed to open Mod Menu mods screen", e);
                return null;
            }
        });
    }

    public static void register(String id, Function<Screen, Screen> factory) {
        if (REGISTRY.containsKey(id)) LOGGER.warn("Overriding existing screen registration for id: {}", id);
        REGISTRY.put(id, factory);
    }

    public static Screen openScreen(String id, Screen parent) {
        if (!JsonScreenRegistry.isLoaded()) {
            try {
                JsonScreenRegistry.load(Minecraft.getInstance().getResourceManager());
            } catch (Exception e) {
                LOGGER.error("Failed to lazy load JSON screen registry", e);
            }
        }
        Optional<Identifier> jsonLayout = JsonScreenRegistry.getLayoutId(id);
        if (jsonLayout.isPresent()) {
            return new JsonScreen(parent, jsonLayout.get());
        }
        Function<Screen, Screen> factory = REGISTRY.get(id);
        if (factory == null) {
            LOGGER.error("No screen registered for id: {}", id);
            return null;
        }
        return factory.apply(parent);
    }
}