package net.alan.gui.hud;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.alan.gui.hud.setting.NumberSetting;
import net.alan.gui.hud.setting.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A client module. HUD modules draw something on screen at a position the player sets in the HUD editor;
 * feature modules (zoom, fullbright, ...) just change game behaviour while enabled.
 *
 * <p>To add one: subclass this (or {@link net.alan.gui.hud.module.TextModule} for a text readout),
 * add settings with {@link #add}, then register it in {@link ClientModules#registerAll()} and add its
 * name to the lang file as {@code sirius_ui.module.<id>}.
 */
public abstract class HudModule {
    public enum Category { HUD, VISUAL, UTILITY }

    private final String id;
    private final Category category;
    private final boolean defaultEnabled;
    private boolean enabled;
    private final List<Setting<?>> settings = new ArrayList<>();

    // Position as a fraction of the free space (screen size minus module size), so it stays on screen at any resolution
    private final float defaultX;
    private final float defaultY;
    public float x;
    public float y;
    public final NumberSetting scale;

    /**
     * Whether item stacks can be made yet. Item components are only bound once a world's registries load,
     * so outside a world (e.g. the HUD editor opened from the title screen) {@code new ItemStack} throws.
     */
    public static boolean itemsReady() {
        return Items.AIR.builtInRegistryHolder().areComponentsBound();
    }

    /** A stack of the item, or {@link ItemStack#EMPTY} when no world is loaded and stacks can't be made. */
    public static ItemStack stack(Item item) {
        return itemsReady() ? new ItemStack(item) : ItemStack.EMPTY;
    }

    // Size of the last render, in unscaled GUI pixels
    protected int width = 40;
    protected int height = 12;

    protected HudModule(String id, Category category, boolean defaultEnabled, float defaultX, float defaultY) {
        this.id = id;
        this.category = category;
        this.defaultEnabled = defaultEnabled;
        this.enabled = defaultEnabled;
        this.defaultX = defaultX;
        this.defaultY = defaultY;
        this.x = defaultX;
        this.y = defaultY;
        this.scale = hasHud() ? add(new NumberSetting("scale", "sirius_ui.setting.scale", 1.0, 0.5, 3.0, 0.05)) : null;
    }

    /** Feature module without anything on the HUD. */
    protected HudModule(String id, Category category, boolean defaultEnabled) {
        this(id, category, defaultEnabled, 0, 0);
    }

    protected <S extends Setting<?>> S add(S setting) {
        settings.add(setting);
        return setting;
    }

    public String id() { return id; }
    public Category category() { return category; }
    public String nameKey() { return "sirius_ui.module." + id; }
    public String descriptionKey() { return "sirius_ui.module." + id + ".desc"; }
    public List<Setting<?>> settings() { return Collections.unmodifiableList(settings); }

    public boolean isEnabled() { return enabled; }

    /**
     * Why this module can't be used right now (e.g. a singleplayer-only feature while on a server), or null.
     * Unavailable modules are shown greyed out and can't be toggled.
     */
    public net.minecraft.network.chat.Component unavailableReason() { return null; }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) return;
        this.enabled = enabled;
        if (enabled) onEnable(); else onDisable();
    }

    /** Whether this module draws on the HUD and can be placed in the HUD editor. */
    public boolean hasHud() { return true; }

    /** Shown in the module list (false for always-on movable elements such as the hotbar). */
    public boolean listed() { return true; }

    /** Whether the settings screen shows an on/off switch for this module. */
    public boolean hasToggle() { return true; }

    /** Called when the module's settings screen closes. */
    public void onSettingsClosed() {}

    /** Draws the module at (0, 0) in local, unscaled coordinates. {@code preview} is true in the HUD editor. */
    public void render(GuiGraphicsExtractor graphics, float delta, boolean preview) {}

    /** Full-screen drawing that isn't a movable widget (e.g. screen-edge warnings). Called while enabled, in world. */
    public void renderOverlay(GuiGraphicsExtractor graphics, float delta) {}

    public void tick() {}
    protected void onEnable() {}
    protected void onDisable() {}

    public int width() { return width; }
    public int height() { return height; }
    public float scale() { return scale != null ? scale.getFloat() : 1.0F; }

    // ---- placement (overridden by vanilla HUD elements, which move by an offset instead) ----

    public int[] bounds(int screenWidth, int screenHeight) {
        int w = Math.round(width() * scale());
        int h = Math.round(height() * scale());
        int px = Math.round(x * Math.max(0, screenWidth - w));
        int py = Math.round(y * Math.max(0, screenHeight - h));
        return new int[]{px, py, w, h};
    }

    public void moveTo(int px, int py, int screenWidth, int screenHeight) {
        int w = Math.round(width() * scale());
        int h = Math.round(height() * scale());
        x = screenWidth > w ? Math.max(0, Math.min(1, px / (float) (screenWidth - w))) : 0;
        y = screenHeight > h ? Math.max(0, Math.min(1, py / (float) (screenHeight - h))) : 0;
    }

    public void resetPosition() {
        x = defaultX;
        y = defaultY;
        if (scale != null) scale.reset();
    }

    // ---- persistence ----

    public JsonObject save() {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", enabled);
        json.addProperty("x", x);
        json.addProperty("y", y);
        JsonObject s = new JsonObject();
        for (Setting<?> setting : settings) s.add(setting.id(), setting.toJson());
        json.add("settings", s);
        return json;
    }

    public void load(JsonObject json) {
        if (json.has("enabled")) enabled = json.get("enabled").getAsBoolean();
        if (json.has("x")) x = json.get("x").getAsFloat();
        if (json.has("y")) y = json.get("y").getAsFloat();
        if (json.has("settings")) {
            JsonObject s = json.getAsJsonObject("settings");
            for (Setting<?> setting : settings) {
                JsonElement value = s.get(setting.id());
                if (value != null) {
                    try { setting.fromJson(value); } catch (Exception ignored) {}
                }
            }
        }
    }

    public void resetAll() {
        enabled = defaultEnabled;
        for (Setting<?> setting : settings) setting.reset();
        resetPosition();
    }
}
