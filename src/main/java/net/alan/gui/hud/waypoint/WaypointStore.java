package net.alan.gui.hud.waypoint;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Waypoints of every world and server, stored in config/sirius_ui/waypoints.json under a key for the
 * world ("sp:&lt;save folder&gt;") or server ("mp:&lt;address&gt;"). Only the current world's list is kept in memory.
 */
public final class WaypointStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(WaypointStore.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sirius_ui").resolve("waypoints.json");

    private static JsonObject root;
    private static String currentKey;
    private static final List<Waypoint> current = new ArrayList<>();

    private WaypointStore() {}

    /** Waypoints of the world the player is in (all dimensions). Empty outside a world. */
    public static List<Waypoint> all() {
        refreshWorld();
        return Collections.unmodifiableList(current);
    }

    /** Visible waypoints in the player's current dimension. */
    public static List<Waypoint> inDimension() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return List.of();
        String dim = mc.level.dimension().identifier().toString();
        List<Waypoint> result = new ArrayList<>();
        for (Waypoint w : all()) if (w.visible && w.dimension.equals(dim)) result.add(w);
        return result;
    }

    public static void add(Waypoint waypoint) {
        refreshWorld();
        if (currentKey == null) return;
        current.add(waypoint);
        save();
    }

    public static void remove(Waypoint waypoint) {
        current.remove(waypoint);
        save();
    }

    /** Replaces the world's "last death" waypoint. */
    public static void setDeath(int x, int y, int z, String dimension) {
        refreshWorld();
        if (currentKey == null) return;
        current.removeIf(w -> w.death);
        Waypoint w = new Waypoint("Last Death", x, y, z, dimension, Waypoint.DEATH_COLOR);
        w.death = true;
        current.add(w);
        save();
    }

    public static String nextName() {
        return "Waypoint " + (all().size() + 1);
    }

    /** Colour for the next new waypoint, so neighbours are easy to tell apart. */
    public static int nextColor() {
        return Waypoint.COLORS[all().size() % Waypoint.COLORS.length];
    }

    /** Writes the current world's list to disk. Call after editing a waypoint in place. */
    public static void save() {
        if (currentKey == null) return;
        ensureLoaded();
        JsonArray array = new JsonArray();
        for (Waypoint w : current) array.add(w.toJson());
        root.add(currentKey, array);
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to save {}", FILE, e);
        }
    }

    /** Switches the in-memory list when the player joins another world or server. */
    private static void refreshWorld() {
        String key = worldKey();
        if (key == null ? currentKey == null : key.equals(currentKey)) return;
        currentKey = key;
        current.clear();
        if (key == null) return;
        ensureLoaded();
        JsonElement list = root.get(key);
        if (list != null && list.isJsonArray()) {
            for (JsonElement e : list.getAsJsonArray()) {
                try {
                    current.add(Waypoint.fromJson(e.getAsJsonObject()));
                } catch (Exception ex) {
                    LOGGER.warn("Skipping broken waypoint in {}: {}", key, e);
                }
            }
        }
    }

    private static void ensureLoaded() {
        if (root != null) return;
        root = new JsonObject();
        if (!Files.exists(FILE)) return;
        try (Reader reader = Files.newBufferedReader(FILE)) {
            JsonElement parsed = JsonParser.parseReader(reader);
            if (parsed.isJsonObject()) root = parsed.getAsJsonObject();
        } catch (Exception e) {
            LOGGER.error("Failed to load {}", FILE, e);
        }
    }

    /** Key of the world or server the player is in ("sp:<folder>" / "mp:<address>"), or null outside a world. */
    public static String currentWorldKey() {
        return worldKey();
    }

    private static String worldKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        if (mc.getSingleplayerServer() != null) {
            Path folder = mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
            return "sp:" + (folder.getFileName() != null ? folder.getFileName().toString() : "world");
        }
        ServerData server = mc.getCurrentServer();
        return server != null ? "mp:" + server.ip.toLowerCase(java.util.Locale.ROOT) : "mp:unknown";
    }
}
