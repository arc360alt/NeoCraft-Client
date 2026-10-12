package net.alan.gui.hud.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Arrays;
import java.util.List;

/** One of a fixed list of options; option names are translated as {@code <nameKey>.<option>}. */
public class ChoiceSetting extends Setting<String> {
    private final List<String> options;

    public ChoiceSetting(String id, String nameKey, String defaultValue, String... options) {
        super(id, nameKey, defaultValue);
        this.options = Arrays.asList(options);
    }

    public List<String> options() { return options; }

    public void cycle(int direction) {
        int i = options.indexOf(get());
        set(options.get(Math.floorMod(i + direction, options.size())));
    }

    public boolean is(String option) { return get().equals(option); }

    public String optionKey() { return nameKey() + "." + get(); }

    @Override public JsonElement toJson() { return new JsonPrimitive(get()); }
    @Override
    public void fromJson(JsonElement json) {
        String v = json.getAsString();
        if (options.contains(v)) set(v);
    }
}
