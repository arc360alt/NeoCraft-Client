package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.renderer.state.LightmapRenderState;

/** Lights up dark areas by boosting the lightmap. */
public class FullbrightModule extends HudModule {
    private final ChoiceSetting mode = add(new ChoiceSetting("mode", "sirius_ui.setting.fullbright_mode", "gamma", "gamma", "night_vision"));
    private final NumberSetting strength = add(new NumberSetting("strength", "sirius_ui.setting.strength", 10, 1, 16, 0.5));

    public FullbrightModule() {
        super("fullbright", Category.VISUAL, false);
    }

    @Override
    public boolean hasHud() { return false; }

    public void apply(LightmapRenderState state) {
        if (mode.is("night_vision")) {
            state.nightVisionEffectIntensity = 1.0F;
        } else {
            state.brightness = strength.getFloat();
        }
        state.needsUpdate = true;
    }
}
