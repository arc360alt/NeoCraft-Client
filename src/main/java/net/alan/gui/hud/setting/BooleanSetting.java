package net.alan.gui.hud.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class BooleanSetting extends Setting<Boolean> {
    public BooleanSetting(String id, String nameKey, boolean defaultValue) {
        super(id, nameKey, defaultValue);
    }

    public void toggle() { set(!get()); }

    @Override public JsonElement toJson() { return new JsonPrimitive(get()); }
    @Override public void fromJson(JsonElement json) { set(json.getAsBoolean()); }
}
