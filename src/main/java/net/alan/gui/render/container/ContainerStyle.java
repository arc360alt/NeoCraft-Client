package net.alan.gui.render.container;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.alan.gui.render.screen.BackgroundRenderer;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Look of a vanilla container screen, read from {@code assets/<ns>/containers/<id>.json}.
 * Slot positions come from the container itself; this only controls how things are drawn.
 */
public record ContainerStyle(
        Identifier panel,
        Identifier slot,
        Set<Integer> largeSlots,
        List<Decoration> decorations,
        Integer labelColor,
        Identifier litProgressSprite,
        Identifier burnProgressSprite
) {
    public record Decoration(Identifier sprite, int x, int y, int width, int height) {}

    public static ContainerStyle fromJson(JsonObject json) {
        Identifier panel = sprite(json, "panel");
        Identifier slot = sprite(json, "slot");
        Set<Integer> largeSlots = new HashSet<>();
        if (json.has("large_slots")) {
            for (JsonElement e : json.getAsJsonArray("large_slots")) {
                largeSlots.add(e.getAsInt());
            }
        }
        List<Decoration> decorations = new ArrayList<>();
        if (json.has("decorations")) {
            JsonArray array = json.getAsJsonArray("decorations");
            for (JsonElement e : array) {
                JsonObject d = e.getAsJsonObject();
                Identifier id = sprite(d, "sprite");
                if (id != null) {
                    decorations.add(new Decoration(id, d.get("x").getAsInt(), d.get("y").getAsInt(),
                            d.get("width").getAsInt(), d.get("height").getAsInt()));
                }
            }
        }
        Integer labelColor = json.has("label_color")
                ? BackgroundRenderer.parseColor(json.get("label_color").getAsString()) : null;
        return new ContainerStyle(panel, slot, largeSlots, decorations, labelColor,
                sprite(json, "lit_progress_sprite"), sprite(json, "burn_progress_sprite"));
    }

    private static Identifier sprite(JsonObject json, String key) {
        return json.has(key) ? Identifier.tryParse(json.get(key).getAsString()) : null;
    }
}
