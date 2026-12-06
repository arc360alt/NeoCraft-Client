package net.alan.gui.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.alan.gui.Config;
import net.alan.gui.Main;
import net.alan.gui.data.source.CardDataSourceRegistry;
import net.alan.gui.data.source.DeleteConfirmDataSource;
import net.alan.gui.data.source.ServerListDataSource;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.Trackers;
import net.alan.gui.hud.module.ZoomModule;
import net.alan.gui.hud.screen.ClientSettingsScreen;
import net.alan.gui.hud.screen.HudEditorScreen;
import net.alan.gui.util.McCompat;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MainClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger(Main.MOD_ID);

    private static KeyMapping openClientKey;
    private static KeyMapping editHudKey;

    @Override
    public void onInitializeClient() {
        Config.load();
        CardDataSourceRegistry.register("delete_confirm_info", new DeleteConfirmDataSource());
        ClientModules.init();
        net.alan.gui.hud.BlockHarvester.register();
        net.alan.gui.hud.SessionTracker.register();
        net.alan.gui.hud.FurnaceTracker.register();
        net.alan.gui.items.ItemsOverlay.register();
        registerKeys();
        ClientTickEvents.START_CLIENT_TICK.register(client -> net.alan.gui.util.ClientTasks.run());
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ServerListDataSource.tick();
            net.alan.gui.data.source.EssentialInvitesDataSource.tick();
            ClientModules.tick();
            if (client.level == null) {
                Trackers.resetWorld();
                net.alan.gui.items.ItemsOverlay.resetWorld();
                net.alan.gui.hud.map.WorldMapCache.clear();
            }
            while (openClientKey.consumeClick()) {
                if (McCompat.getScreen() == null) McCompat.setScreen(new ClientSettingsScreen(null));
            }
            while (editHudKey.consumeClick()) {
                if (McCompat.getScreen() == null) McCompat.setScreen(new HudEditorScreen(null));
            }
            while (net.alan.gui.hud.module.WaypointsModule.addKey.consumeClick()) {
                if (McCompat.getScreen() == null && ClientModules.active("waypoints")) net.alan.gui.hud.module.WaypointsModule.addHere();
            }
            while (net.alan.gui.hud.module.WorldMapModule.key.consumeClick()) {
                if (McCompat.getScreen() == null && client.player != null && ClientModules.active("world_map")) {
                    McCompat.setScreen(new net.alan.gui.hud.map.WorldMapScreen());
                }
            }
            while (net.alan.gui.hud.module.WaypointsModule.listKey.consumeClick()) {
                if (McCompat.getScreen() == null) McCompat.setScreen(new net.alan.gui.hud.screen.WaypointsScreen(null));
            }
        });
        LOGGER.info("SIRIUS Ui loaded " + Main.MOD_ID + " by " + Main.AUTHOR);
    }

    private static void registerKeys() {
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Main.MOD_ID, "client"));
        openClientKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.sirius_ui.open_client", InputConstants.KEY_RSHIFT, category));
        editHudKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.sirius_ui.edit_hud", InputConstants.UNKNOWN.getValue(), category));
        ZoomModule.key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.sirius_ui.zoom", InputConstants.KEY_C, category));
        net.alan.gui.hud.module.WaypointsModule.addKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.sirius_ui.waypoint_add", InputConstants.KEY_B, category));
        net.alan.gui.hud.module.WaypointsModule.listKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.sirius_ui.waypoint_list", InputConstants.KEY_N, category));
        net.alan.gui.hud.module.WorldMapModule.key = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.sirius_ui.world_map", InputConstants.KEY_M, category));
    }
}
