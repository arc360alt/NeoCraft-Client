package net.alan.gui.render.container;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.alan.gui.Config;
import net.alan.gui.Main;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.client.gui.screens.inventory.FurnaceScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.gui.screens.inventory.SmokerScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.Map;
import java.util.Optional;

public final class ContainerStyles {
    private static final Logger LOGGER = LoggerFactory.getLogger(ContainerStyles.class);

    // Exact classes only, so modded subclasses with their own layouts keep their textures
    private static final Map<Class<?>, String> STYLE_IDS = Map.of(
            InventoryScreen.class, "inventory",
            CraftingScreen.class, "crafting",
            FurnaceScreen.class, "furnace",
            BlastFurnaceScreen.class, "blast_furnace",
            SmokerScreen.class, "smoker",
            // Chests, double chests, ender chests, barrels and minecart chests all use ContainerScreen
            ContainerScreen.class, "chest",
            ShulkerBoxScreen.class, "shulker_box"
    );

    private ContainerStyles() {}

    /** Loads the style for a screen, or returns null to keep the vanilla look. */
    public static ContainerStyle forScreen(Screen screen) {
        if (!Config.ENABLE_CUSTOM_UI.get()) return null;
        String id = STYLE_IDS.get(screen.getClass());
        return id != null ? byId(id) : null;
    }

    /** Loads {@code containers/<id>.json}, or returns null when it is missing or custom UI is off. */
    public static ContainerStyle byId(String id) {
        if (!Config.ENABLE_CUSTOM_UI.get()) return null;
        Identifier location = Identifier.fromNamespaceAndPath(Main.MOD_ID, "containers/" + id + ".json");
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) return null;
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            return ContainerStyle.fromJson(json);
        } catch (Exception e) {
            LOGGER.error("Failed to load container style {}", location, e);
            return null;
        }
    }
}
