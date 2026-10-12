package net.alan.gui.hud.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * A user-built list of keys or mouse buttons. Each entry keeps its key name (e.g. "key.keyboard.e"),
 * an optional alias shown instead of the key's own name, and where it sits in the owner's layout.
 */
public class KeyListSetting extends Setting<List<KeyListSetting.Entry>> {
    /** Marks an entry the owner has not placed yet. */
    public static final int UNPLACED = Integer.MIN_VALUE;

    public static final class Entry {
        public final String keyName;
        public String alias = "";
        public int col = UNPLACED;
        public int row = UNPLACED;
        public int width;

        public Entry(String keyName) {
            this.keyName = keyName;
        }

        /** The key, or null when the name isn't known to this Minecraft version. */
        public InputConstants.Key key() {
            try {
                InputConstants.Key key = InputConstants.getKey(keyName);
                return key == InputConstants.UNKNOWN ? null : key;
            } catch (Exception e) {
                return null;
            }
        }

        public boolean placed() { return row != UNPLACED && col != UNPLACED; }

        /** The alias if one is set, otherwise the key's own name. */
        public String label() {
            if (!alias.isBlank()) return alias;
            InputConstants.Key key = key();
            return key != null ? key.getDisplayName().getString() : keyName;
        }
    }

    private final int maxKeys;

    public KeyListSetting(String id, String nameKey, int maxKeys) {
        super(id, nameKey, List.of());
        this.maxKeys = maxKeys;
        this.value = new ArrayList<>();
    }

    /** Entries whose key exists in this Minecraft version. */
    public List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (Entry e : get()) if (e.key() != null) entries.add(e);
        return entries;
    }

    public boolean isFull() { return get().size() >= maxKeys; }

    /** Adds the key unless it is already listed or the list is full; returns the new entry. */
    public Entry add(InputConstants.Key key) {
        if (key == InputConstants.UNKNOWN || isFull()) return null;
        for (Entry e : get()) if (e.keyName.equals(key.getName())) return null;
        Entry entry = new Entry(key.getName());
        get().add(entry);
        return entry;
    }

    public void remove(Entry entry) { get().remove(entry); }

    @Override
    public void set(List<Entry> value) { this.value = new ArrayList<>(value); }

    @Override
    public void reset() { this.value = new ArrayList<>(); }

    @Override
    public JsonElement toJson() {
        JsonArray array = new JsonArray();
        for (Entry e : get()) {
            JsonObject o = new JsonObject();
            o.addProperty("key", e.keyName);
            if (!e.alias.isBlank()) o.addProperty("alias", e.alias);
            if (e.placed()) {
                o.addProperty("col", e.col);
                o.addProperty("row", e.row);
                o.addProperty("width", e.width);
            }
            array.add(o);
        }
        return array;
    }

    @Override
    public void fromJson(JsonElement json) {
        List<Entry> entries = new ArrayList<>();
        for (JsonElement el : json.getAsJsonArray()) {
            // Older configs stored plain key names
            if (el.isJsonPrimitive()) {
                entries.add(new Entry(el.getAsString()));
                continue;
            }
            JsonObject o = el.getAsJsonObject();
            Entry e = new Entry(o.get("key").getAsString());
            if (o.has("alias")) e.alias = o.get("alias").getAsString();
            if (o.has("col") && o.has("row")) {
                e.col = o.get("col").getAsInt();
                e.row = o.get("row").getAsInt();
                e.width = o.has("width") ? o.get("width").getAsInt() : 2;
            }
            entries.add(e);
        }
        set(entries);
    }
}
