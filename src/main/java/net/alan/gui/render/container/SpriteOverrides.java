package net.alan.gui.render.container;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.alan.gui.Main;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Redirects vanilla GUI sprites (e.g. {@code minecraft:recipe_book/tab}) to SIRIUS Ui ones, as listed in
 * {@code assets/sirius_ui/sprite_overrides.json}. Re-read whenever the GUI sprite atlas is rebuilt.
 */
public final class SpriteOverrides {
    private static final Logger LOGGER = LoggerFactory.getLogger(SpriteOverrides.class);
    private static final Identifier LOCATION = Identifier.fromNamespaceAndPath(Main.MOD_ID, "sprite_overrides.json");
    private static Map<Identifier, Identifier> overrides;

    private SpriteOverrides() {}

    public static void invalidate() {
        overrides = null;
    }

    public static Identifier get(Identifier sprite) {
        if (overrides == null) {
            overrides = load();
        }
        return overrides.get(sprite);
    }

    private static Map<Identifier, Identifier> load() {
        Map<Identifier, Identifier> map = new HashMap<>();
        try {
            for (Resource resource : Minecraft.getInstance().getResourceManager().getResourceStack(LOCATION)) {
                try (Reader reader = resource.openAsReader()) {
                    JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
                        if (entry.getKey().startsWith("_")) continue;
                        Identifier from = Identifier.tryParse(entry.getKey());
                        Identifier to = Identifier.tryParse(entry.getValue().getAsString());
                        if (from != null && to != null) map.put(from, to);
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load {}", LOCATION, e);
        }
        return map;
    }
}
