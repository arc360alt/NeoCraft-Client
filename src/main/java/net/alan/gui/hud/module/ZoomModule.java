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

    private static final float MIN_ZOOM = 1.0F;
    private static final float MAX_ZOOM = 50.0F;

    private float current = 1.0F;
    // Zoom level while the key is held; starts at the configured level and follows the scroll wheel
    private float level = -1;
    private boolean wasZooming;
    private float previous = 1.0F;
    private boolean cinematicApplied;
    private boolean savedSmoothCamera;

    public ZoomModule() {
        super("zoom", Category.UTILITY, true);
    }

    @Override
    public boolean hasHud() { return false; }

    public boolean zooming() {
        return key != null && key.isDown() && Minecraft.getInstance().player != null;
    }

    @Override
    public void tick() {
        boolean zooming = zooming();
        if (zooming && !wasZooming && (level < 0 || resetOnRelease.get())) {
            level = factor.getFloat();
        }
        wasZooming = zooming;
        float target = zooming ? level : 1.0F;
        previous = current;
        current = smooth.get() ? current + (target - current) * 0.5F : target;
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
        return true;
    }

    /** Divides the field of view while zooming. */
    public float apply(float fov, float partialTick) {
        float zoom = previous + (current - previous) * partialTick;
        return zoom > 1.0F ? fov / zoom : fov;
    }
}
