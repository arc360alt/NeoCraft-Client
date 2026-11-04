package net.alan.gui.hud.setting;

import com.google.gson.JsonElement;

/** A single configurable option of a module; the settings screen builds its controls from these. */
public abstract class Setting<T> {
    private final String id;
    private final String nameKey;
    private final T defaultValue;
    protected T value;

    protected Setting(String id, String nameKey, T defaultValue) {
        this.id = id;
        this.nameKey = nameKey;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String id() { return id; }
    public String nameKey() { return nameKey; }
    public T get() { return value; }
    public void set(T value) { this.value = value; }
    public void reset() { this.value = defaultValue; }

    protected T defaults() { return defaultValue; }

    /** Listed in the module settings screen. */
    public boolean visible() { return true; }

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement json);
}
