package net.alan.gui.hud.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import net.minecraft.client.gui.screens.Screen;

import java.util.function.Consumer;

/** A button row in the settings screen (e.g. "Open Crosshair Editor"); stores nothing. */
public class ActionSetting extends Setting<Boolean> {
    private final String buttonKey;
    private final Consumer<Screen> action;

    /** {@code action} receives the settings screen, so a screen it opens can return to it. */
    public ActionSetting(String id, String nameKey, String buttonKey, Consumer<Screen> action) {
        super(id, nameKey, false);
        this.buttonKey = buttonKey;
        this.action = action;
    }

    public String buttonKey() { return buttonKey; }

    public void run(Screen from) { action.accept(from); }

    @Override public JsonElement toJson() { return JsonNull.INSTANCE; }
    @Override public void fromJson(JsonElement json) {}
}
