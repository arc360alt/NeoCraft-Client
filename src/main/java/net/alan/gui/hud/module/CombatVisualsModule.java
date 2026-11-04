package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.NumberSetting;

/** Hit colour of hurt mobs and players, how far the camera tilts when you take damage, and a lower, fainter fire overlay. */
public class CombatVisualsModule extends HudModule {
    /** Vanilla's hurt tint (translucent red). */
    public static final int VANILLA_HIT_COLOR = 0xB3FF0000;

    private final BooleanSetting customHit = add(new BooleanSetting("custom_hit", "sirius_ui.setting.custom_hit_color", true));
    private final ColorSetting hitColor = add(new ColorSetting("hit_color", "sirius_ui.setting.hit_color", 0x99AA55FF));
    private final NumberSetting tilt = add(new NumberSetting("tilt", "sirius_ui.setting.damage_tilt", 100, 0, 100, 5));
    private final NumberSetting fireHeight = add(new NumberSetting("fire_height", "sirius_ui.setting.fire_lower", 30, 0, 60, 5));
    private final NumberSetting fireOpacity = add(new NumberSetting("fire_opacity", "sirius_ui.setting.fire_opacity", 100, 10, 100, 5));

    // Colour currently in the overlay texture
    private int applied = VANILLA_HIT_COLOR;

    public CombatVisualsModule() {
        super("combat_visuals", Category.VISUAL, false);
    }

    @Override public boolean hasHud() { return false; }

    @Override
    public void tick() {
        updateHitColor(customHit.get() ? hitColor.get() : VANILLA_HIT_COLOR);
    }

    @Override
    protected void onDisable() {
        updateHitColor(VANILLA_HIT_COLOR);
    }

    private void updateHitColor(int color) {
        if (color != applied && net.alan.gui.render.HitColor.apply(color)) applied = color;
    }

    /** Multiplier for the damage tilt (0..1). */
    public double tiltScale() { return tilt.get() / 100.0; }

    /** How far down the fire overlay is moved, in screen-height units of the fire quads. */
    public float fireDrop() { return fireHeight.getFloat() / 100F; }

    public float fireAlpha() { return fireOpacity.getFloat() / 100F; }
}
