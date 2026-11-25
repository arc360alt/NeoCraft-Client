package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** Hold the zoom key to zoom in. */
public class ZoomModule extends HudModule {
    public static KeyMapping key;

    private final NumberSetting factor = add(new NumberSetting("factor", "sirius_ui.setting.zoom_factor", 4, 1.5, 15, 0.5));
    private final BooleanSetting scrollZoom = add(new BooleanSetting("scroll_zoom", "sirius_ui.setting.scroll_zoom", true));
    private final BooleanSetting resetOnRelease = add(new BooleanSetting("reset_on_release", "sirius_ui.setting.reset_on_release", true));
    private final BooleanSetting smooth = add(new BooleanSetting("smooth", "sirius_ui.setting.smooth", true));
    private final BooleanSetting cinematic = add(new BooleanSetting("cinematic", "sirius_ui.setting.cinematic_camera", false));
    private final net.alan.gui.hud.setting.ChoiceSetting mode = add(new net.alan.gui.hud.setting.ChoiceSetting("mode", "sirius_ui.setting.zoom_mode", "hold", "hold", "toggle"));
    private final NumberSetting speed = add(new NumberSetting("speed", "sirius_ui.setting.zoom_speed", 50, 10, 100, 5));
    private final BooleanSetting scaleSensitivity = add(new BooleanSetting("scale_sensitivity", "sirius_ui.setting.zoom_sensitivity", true));
    public final BooleanSetting hideHand = add(new BooleanSetting("hide_hand", "sirius_ui.setting.zoom_hide_hand", true));
    private final BooleanSetting indicator = add(new BooleanSetting("indicator", "sirius_ui.setting.zoom_indicator", true));

    private static final float MIN_ZOOM = 1.0F;
    private static final float MAX_ZOOM = 50.0F;

    private float current = 1.0F;
    // Zoom level while the key is held; starts at the configured level and follows the scroll wheel
    private float level = -1;
    private boolean wasZooming;
    private float previous = 1.0F;
    private boolean cinematicApplied;
    private boolean savedSmoothCamera;
    private boolean toggled;
    private long lastScrollMs;

    public ZoomModule() {
        super("zoom", Category.UTILITY, true);
    }

    @Override
    public boolean hasHud() { return false; }

    public boolean zooming() {
        if (key == null || Minecraft.getInstance().player == null) return false;
        return mode.is("toggle") ? toggled : key.isDown();
    }

    /** Current zoom factor (1 = none), for scaling mouse sensitivity and hiding the hand. */
    public float zoomLevel() { return current; }

    /** Mouse movement multiplier while zoomed, so aiming doesn't get twitchy. */
    public double sensitivityScale() {
        return scaleSensitivity.get() && current > 1.0F ? 1.0 / current : 1.0;
    }

    @Override
    public void tick() {
        if (mode.is("toggle")) {
            while (key != null && key.consumeClick()) toggled = !toggled;
            if (Minecraft.getInstance().player == null) toggled = false;
        }
        boolean zooming = zooming();
        if (zooming && !wasZooming && (level < 0 || resetOnRelease.get())) {
            level = factor.getFloat();
        }
        wasZooming = zooming;
        float target = zooming ? level : 1.0F;
        previous = current;
        current = smooth.get() ? current + (target - current) * (speed.getFloat() / 100F) : target;
        if (Math.abs(current - target) < 0.01F) current = target;

        Minecraft mc = Minecraft.getInstance();
        boolean wantCinematic = cinematic.get() && zooming();
        if (wantCinematic && !cinematicApplied) {
            savedSmoothCamera = mc.options.smoothCamera;
            mc.options.smoothCamera = true;
            cinematicApplied = true;
        } else if (!wantCinematic && cinematicApplied) {
            mc.options.smoothCamera = savedSmoothCamera;
            cinematicApplied = false;
        }
    }

    /**
     * Mouse wheel while the zoom key is held: each notch zooms in or out by 15%.
     * Returns true if the scroll was used (so the hotbar doesn't also change slot).
     */
    public boolean scroll(double amount) {
        if (!scrollZoom.get() || !zooming() || amount == 0) return false;
        if (level < 0) level = factor.getFloat();
        level = (float) Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, level * Math.pow(1.15, amount)));
        lastScrollMs = System.currentTimeMillis();
        return true;
    }

    /** Shows the zoom level under the crosshair for a moment after scrolling. */
    @Override
    public void renderOverlay(net.minecraft.client.gui.GuiGraphicsExtractor g, float delta) {
        if (!indicator.get() || !zooming()) return;
        long age = System.currentTimeMillis() - lastScrollMs;
        if (age > 1200) return;
        int alpha = (int) (255 * Math.min(1, (1200 - age) / 300.0));
        if (alpha < 8) return;
        String text = String.format(java.util.Locale.ROOT, "%.1fx", level);
        var font = Minecraft.getInstance().font;
        g.text(font, text, (g.guiWidth() - font.width(text)) / 2, g.guiHeight() / 2 + 12, (alpha << 24) | 0xE0E4EA, true);
    }

    /** Divides the field of view while zooming. */
    public float apply(float fov, float partialTick) {
        float zoom = previous + (current - previous) * partialTick;
        return zoom > 1.0F ? fov / zoom : fov;
    }
}
