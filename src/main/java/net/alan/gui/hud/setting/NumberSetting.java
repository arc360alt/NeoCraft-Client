package net.alan.gui.hud.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** A number edited with a slider, snapped to {@code step}. */
public class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public NumberSetting(String id, String nameKey, double defaultValue, double min, double max, double step) {
        super(id, nameKey, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public double min() { return min; }
    public double max() { return max; }
    public double step() { return step; }

    public int getInt() { return (int) Math.round(get()); }
    public float getFloat() { return get().floatValue(); }

    @Override
    public void set(Double value) {
        double v = Math.max(min, Math.min(max, value));
        if (step > 0) v = Math.round((v - min) / step) * step + min;
        super.set(v);
    }

    /** Sets the value from a 0..1 slider position. */
    public void setProgress(double progress) {
        set(min + (max - min) * Math.max(0, Math.min(1, progress)));
    }

    public double progress() {
        return max == min ? 0 : (get() - min) / (max - min);
    }

    public String display() {
        return step >= 1 ? String.valueOf(getInt()) : String.format("%.2f", get()).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    @Override public JsonElement toJson() { return new JsonPrimitive(get()); }
    @Override public void fromJson(JsonElement json) { set(json.getAsDouble()); }
}
