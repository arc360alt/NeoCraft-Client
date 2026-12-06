package net.alan.gui.hud.module;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.HudModule;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Favorite worlds: a star next to every world in the world list; starred worlds stay at the top.
 * Worlds are remembered by their save folder name, so renaming a world keeps it starred.
 * The star itself is drawn by {@link net.alan.gui.widget.DynamicListWidget}.
 */
public class FavoriteWorldsModule extends HudModule {
    private final Set<String> favorites = new LinkedHashSet<>();

    public FavoriteWorldsModule() {
        super("favorite_worlds", Category.UTILITY, true);
    }

    @Override public boolean hasHud() { return false; }

    public static FavoriteWorldsModule active() {
        return ClientModules.active("favorite_worlds") ? ClientModules.get("favorite_worlds") : null;
    }

    public boolean isFavorite(String levelId) {
        return favorites.contains(levelId);
    }

    public void toggle(String levelId) {
        if (!favorites.remove(levelId)) favorites.add(levelId);
        ClientModules.save();
    }

    @Override
    public JsonObject save() {
        JsonObject json = super.save();
        JsonArray worlds = new JsonArray();
        for (String id : favorites) worlds.add(id);
        json.add("worlds", worlds);
        return json;
    }

    @Override
    public void load(JsonObject json) {
        super.load(json);
        favorites.clear();
        if (json.has("worlds") && json.get("worlds").isJsonArray()) {
            for (JsonElement e : json.getAsJsonArray("worlds")) favorites.add(e.getAsString());
        }
    }
}
