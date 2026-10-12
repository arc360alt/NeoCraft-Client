package net.alan.gui.video;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.NumberSetting;

/**
 * Presents every {@link VideoConfig} knob as a module setting, so the regular module settings screen
 * can edit them. The settings hold no value of their own: they read and write the live game options.
 */
public class VideoConfigModule extends HudModule {
    public VideoConfigModule() {
        super("video_config", Category.VISUAL, true);
        for (VideoConfig.Knob<?> knob : VideoConfig.knobs()) add(bind(knob));
    }

    @SuppressWarnings("unchecked")
    private static net.alan.gui.hud.setting.Setting<?> bind(VideoConfig.Knob<?> knob) {
        return switch (knob.kind) {
            case BOOL -> {
                VideoConfig.Knob<Boolean> k = (VideoConfig.Knob<Boolean>) knob;
                yield new BooleanSetting(knob.id, knob.nameKey(), false) {
                    @Override public Boolean get() { return Boolean.TRUE.equals(k.get()); }
                    @Override public void set(Boolean value) { k.set(value); }
                    @Override public void reset() {}
                    @Override public void fromJson(JsonElement json) {}
                };
            }
            case NUMBER -> {
                VideoConfig.Knob<Double> k = (VideoConfig.Knob<Double>) knob;
                yield new NumberSetting(knob.id, knob.nameKey(), knob.min, knob.min, knob.max, knob.step) {
                    @Override public Double get() { Double v = k.get(); return v != null ? v : min(); }
                    @Override public void set(Double value) {
                        double v = Math.max(min(), Math.min(max(), value));
                        v = Math.round((v - min()) / step()) * step() + min();
                        if (Math.abs(v - get()) > 1e-9) k.set(v);
                    }
                    @Override public void reset() {}
                    @Override public void fromJson(JsonElement json) {}
                };
            }
            case CHOICE -> {
                VideoConfig.Knob<String> k = (VideoConfig.Knob<String>) knob;
                yield new ChoiceSetting(knob.id, knob.nameKey(), knob.choices.get(0), knob.choices.toArray(String[]::new)) {
                    @Override public String get() { String v = k.get(); return v != null ? v : options().get(0); }
                    @Override public void set(String value) { k.set(value); }
                    @Override public void reset() {}
                    @Override public void fromJson(JsonElement json) {}
                };
            }
        };
    }

    @Override public boolean hasHud() { return false; }
    @Override public boolean listed() { return false; }
    @Override public boolean hasToggle() { return false; }

    /** "Reset" in the settings screen goes back to Minecraft's defaults. */
    @Override
    public void resetAll() {
        VideoConfig.apply(VideoConfig.defaultPreset());
    }

    @Override
    public void onSettingsClosed() {
        VideoConfig.save();
    }

    // Nothing is stored in the client config: the values live in the game's own option files
    @Override public JsonObject save() { return new JsonObject(); }
    @Override public void load(JsonObject json) {}
}
