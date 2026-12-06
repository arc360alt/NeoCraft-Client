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

    // Defaults, and the old saved format: position as a fraction of the free space (screen size minus module size)
    private final float defaultX;
    private final float defaultY;
    public float x;
    public float y;

    /*
     * Placement: the element is pinned to the left edge, centre or right edge of the screen (and top, centre or
     * bottom), at a fixed distance in GUI pixels. Resizing the window or changing the GUI scale then keeps each
     * element at the same spot relative to its corner instead of sliding it proportionally into its neighbours.
     * An anchor of -1 means the position is still a fraction (defaults, older configs); it is converted the
     * first time the element is drawn, once its real size is known.
     */
    private static final int START = 0, CENTER = 1, END = 2;
    private int anchorX = -1, anchorY = -1;
    private float offsetX, offsetY;
    private boolean rendered;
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
        if (anchorX < 0 || anchorY < 0) {
            int px = Math.round(x * Math.max(0, screenWidth - w));
            int py = Math.round(y * Math.max(0, screenHeight - h));
            // Pin it where it is now; from here on it keeps its place when the screen changes size
            if (rendered && screenWidth > 0 && screenHeight > 0) moveTo(px, py, screenWidth, screenHeight);
            return new int[]{px, py, w, h};
        }
        int px = place(anchorX, offsetX, screenWidth, w);
        int py = place(anchorY, offsetY, screenHeight, h);
        // Never off screen, even when the window gets smaller than the layout
        px = Math.max(0, Math.min(Math.max(0, screenWidth - w), px));
        py = Math.max(0, Math.min(Math.max(0, screenHeight - h), py));
        return new int[]{px, py, w, h};
    }

    public void moveTo(int px, int py, int screenWidth, int screenHeight) {
        int w = Math.round(width() * scale());
        int h = Math.round(height() * scale());
        px = Math.max(0, Math.min(Math.max(0, screenWidth - w), px));
        py = Math.max(0, Math.min(Math.max(0, screenHeight - h), py));
        anchorX = anchorFor(px, w, screenWidth);
        anchorY = anchorFor(py, h, screenHeight);
        offsetX = offsetFor(anchorX, px, w, screenWidth);
        offsetY = offsetFor(anchorY, py, h, screenHeight);
        // Keep the old fraction in step too, for older versions reading the same config
        x = screenWidth > w ? Math.max(0, Math.min(1, px / (float) (screenWidth - w))) : 0;
        y = screenHeight > h ? Math.max(0, Math.min(1, py / (float) (screenHeight - h))) : 0;
    }

    /** Pinned to whichever third of the screen the element's centre is in. */
    private static int anchorFor(int pos, int size, int screen) {
        float centre = pos + size / 2F;
        if (centre < screen / 3F) return START;
        if (centre > screen * 2F / 3F) return END;
        return CENTER;
    }

    /** Distance from the anchor: left/top edge to the screen's, centre to centre, or right/bottom edge to the screen's. */
    private static float offsetFor(int anchor, int pos, int size, int screen) {
        return switch (anchor) {
            case START -> pos;
            case CENTER -> pos - (screen - size) / 2F;
            default -> screen - size - pos;
        };
    }

    private static int place(int anchor, float offset, int screen, int size) {
        return switch (anchor) {
            case START -> Math.round(offset);
            case CENTER -> Math.round((screen - size) / 2F + offset);
            default -> Math.round(screen - size - offset);
        };
    }

    /** Called after the element has been drawn, so its size is real and its position can be pinned. */
    public void markRendered() {
        rendered = true;
    }

    public void resetPosition() {
        x = defaultX;
        y = defaultY;
        anchorX = -1;
        anchorY = -1;
        if (scale != null) scale.reset();
    }

    // ---- persistence ----

    public JsonObject save() {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", enabled);
        json.addProperty("x", x);
        json.addProperty("y", y);
        if (anchorX >= 0 && anchorY >= 0) {
            json.addProperty("anchor_x", anchorX);
            json.addProperty("anchor_y", anchorY);
            json.addProperty("offset_x", offsetX);
            json.addProperty("offset_y", offsetY);
        }
        JsonObject s = new JsonObject();
        for (Setting<?> setting : settings) s.add(setting.id(), setting.toJson());
        json.add("settings", s);
        return json;
    }

    public void load(JsonObject json) {
        if (json.has("enabled")) enabled = json.get("enabled").getAsBoolean();
        if (json.has("x")) x = json.get("x").getAsFloat();
        if (json.has("y")) y = json.get("y").getAsFloat();
        if (json.has("anchor_x") && json.has("anchor_y")) {
            anchorX = Math.max(START, Math.min(END, json.get("anchor_x").getAsInt()));
            anchorY = Math.max(START, Math.min(END, json.get("anchor_y").getAsInt()));
            offsetX = json.has("offset_x") ? json.get("offset_x").getAsFloat() : 0;
            offsetY = json.has("offset_y") ? json.get("offset_y").getAsFloat() : 0;
        } else {
            anchorX = -1;
            anchorY = -1;
        }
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
