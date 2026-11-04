package net.alan.gui.screenshot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Favourites and tags of screenshots, kept in {@code screenshots/.neocraft_meta.json} next to the images. */
public final class ScreenshotMeta {
    private static final Logger LOGGER = LoggerFactory.getLogger(ScreenshotMeta.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private JsonObject root = new JsonObject();

    public ScreenshotMeta(Path folder) {
        this.file = folder.resolve(".neocraft_meta.json");
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                root = JsonParser.parseReader(r).getAsJsonObject();
            } catch (Exception e) {
                LOGGER.warn("Failed to read {}", file, e);
            }
        }
    }

    private JsonObject entry(String name, boolean create) {
        JsonElement e = root.get(name);
        if (e != null && e.isJsonObject()) return e.getAsJsonObject();
        if (!create) return null;
        JsonObject o = new JsonObject();
        root.add(name, o);
        return o;
    }

    public boolean isFavorite(String name) {
        JsonObject e = entry(name, false);
        return e != null && e.has("favorite") && e.get("favorite").getAsBoolean();
    }

    public void toggleFavorite(String name) {
        entry(name, true).addProperty("favorite", !isFavorite(name));
        save();
    }

    public List<String> tags(String name) {
        List<String> tags = new ArrayList<>();
        JsonObject e = entry(name, false);
        if (e != null && e.has("tags")) for (JsonElement t : e.getAsJsonArray("tags")) tags.add(t.getAsString());
        return tags;
    }

    /** Sets the tags from comma-separated text; blank entries are dropped and duplicates merged. */
    public void setTags(String name, String text) {
        Set<String> tags = new LinkedHashSet<>();
        for (String t : text.split(",")) {
            String tag = t.trim().toLowerCase(Locale.ROOT);
            if (!tag.isEmpty()) tags.add(tag);
        }
        JsonArray array = new JsonArray();
        tags.forEach(array::add);
        entry(name, true).add("tags", array);
        save();
    }

    /** Moves metadata along when a file is renamed or forgets it when deleted ({@code to} = null). */
    public void move(String from, String to) {
        JsonElement e = root.remove(from);
        if (e != null && to != null) root.add(to, e);
        save();
    }

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                GSON.toJson(root, w);
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to save {}", file, e);
        }
    }
}
