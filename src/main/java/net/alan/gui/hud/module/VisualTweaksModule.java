package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;

/**
 * Clearer water (less underwater fog, no underwater overlay) and the position and size of the
 * first-person held item. Low fire and hurt-camera shake live in Combat Visuals.
 */
public class VisualTweaksModule extends HudModule {
    private final BooleanSetting clearWater = add(new BooleanSetting("clear_water", "sirius_ui.setting.clear_water", true));
    private final NumberSetting waterVisibility = add(new NumberSetting("water_visibility", "sirius_ui.setting.water_visibility", 3, 1, 8, 0.5));
    private final BooleanSetting hideWaterOverlay = add(new BooleanSetting("hide_water_overlay", "sirius_ui.setting.hide_water_overlay", true));
    private final NumberSetting handX = add(new NumberSetting("hand_x", "sirius_ui.setting.hand_x", 0, -1, 1, 0.05));
    private final NumberSetting handY = add(new NumberSetting("hand_y", "sirius_ui.setting.hand_y", 0, -1, 1, 0.05));
    private final NumberSetting handZ = add(new NumberSetting("hand_z", "sirius_ui.setting.hand_z", 0, -1, 1, 0.05));
    private final NumberSetting handScale = add(new NumberSetting("hand_scale", "sirius_ui.setting.hand_scale", 1, 0.3, 1.5, 0.05));

    public VisualTweaksModule() {
        super("visual_tweaks", Category.VISUAL, false);
    }

    @Override public boolean hasHud() { return false; }

    /** How much further you can see underwater (1 = vanilla). */
    public float waterFogScale() { return clearWater.get() ? waterVisibility.getFloat() : 1F; }

    public boolean hideWaterOverlay() { return hideWaterOverlay.get(); }

    public float handX() { return handX.getFloat(); }
    public float handY() { return handY.getFloat(); }
    public float handZ() { return handZ.getFloat(); }
    public float handScale() { return handScale.getFloat(); }

    public boolean movesHand() {
        return handX.get() != 0 || handY.get() != 0 || handZ.get() != 0 || handScale.get() != 1;
    }
}
