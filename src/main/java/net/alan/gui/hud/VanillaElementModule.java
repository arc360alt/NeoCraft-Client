package net.alan.gui.hud;

import com.google.gson.JsonObject;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * A vanilla HUD element (hotbar, scoreboard, action bar, boss bar) that can be moved and scaled in the HUD
 * editor. Vanilla still draws it; {@link #push} / {@link #pop} wrap that drawing with the player's offset.
 * Disabling the module hides the element.
 */
public abstract class VanillaElementModule extends HudModule {
    public float offsetX;
    public float offsetY;
    private boolean pushed;

    protected VanillaElementModule(String id, boolean defaultEnabled) {
        super(id, Category.HUD, defaultEnabled, 0, 0);
    }

    /** Where vanilla draws the element by default, as {x, y, w, h} in GUI pixels. */
    protected abstract int[] defaultBounds(int screenWidth, int screenHeight);

    @Override
    public int[] bounds(int screenWidth, int screenHeight) {
        int[] d = defaultBounds(screenWidth, screenHeight);
        float s = scale();
        int w = Math.round(d[2] * s);
        int h = Math.round(d[3] * s);
        int cx = d[0] + d[2] / 2 + Math.round(offsetX);
        int cy = d[1] + d[3] / 2 + Math.round(offsetY);
        return new int[]{cx - w / 2, cy - h / 2, w, h};
    }

    @Override
    public void moveTo(int px, int py, int screenWidth, int screenHeight) {
        int[] current = bounds(screenWidth, screenHeight);
        offsetX += px - current[0];
        offsetY += py - current[1];
    }

    @Override
    public void resetPosition() {
        offsetX = 0;
        offsetY = 0;
        if (scale != null) scale.reset();
    }

    @Override
    public int width() { return defaultBounds(1, 1)[2]; }

    /** Applies the offset/scale before vanilla draws the element; returns false if it should be hidden. */
    public boolean push(GuiGraphicsExtractor graphics) {
        pushed = false;
        if (!isEnabled()) return false;
        float s = scale();
        if (offsetX == 0 && offsetY == 0 && s == 1.0F) return true;
        int[] d = defaultBounds(graphics.guiWidth(), graphics.guiHeight());
        float cx = d[0] + d[2] / 2.0F;
        float cy = d[1] + d[3] / 2.0F;
        graphics.pose().pushMatrix();
        graphics.pose().translate(cx + offsetX, cy + offsetY);
        graphics.pose().scale(s, s);
        graphics.pose().translate(-cx, -cy);
        pushed = true;
        return true;
    }

    public void pop(GuiGraphicsExtractor graphics) {
        if (pushed) {
            graphics.pose().popMatrix();
            pushed = false;
        }
    }

    @Override
    public JsonObject save() {
        JsonObject json = super.save();
        json.addProperty("offset_x", offsetX);
        json.addProperty("offset_y", offsetY);
        return json;
    }

    @Override
    public void load(JsonObject json) {
        super.load(json);
        if (json.has("offset_x")) offsetX = json.get("offset_x").getAsFloat();
        if (json.has("offset_y")) offsetY = json.get("offset_y").getAsFloat();
    }
}
