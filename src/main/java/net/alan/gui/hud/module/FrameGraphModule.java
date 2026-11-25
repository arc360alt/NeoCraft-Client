package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Arrays;
import java.util.Locale;

/** Graph of recent frame times with 60/30 FPS guide lines, plus average, worst and 1% low FPS. */
public class FrameGraphModule extends HudModule {
    private static final int SAMPLES = 240;

    private final NumberSetting graphWidth = add(new NumberSetting("graph_width", "sirius_ui.setting.width", 120, 60, 240, 10));
    private final NumberSetting graphHeight = add(new NumberSetting("graph_height", "sirius_ui.setting.graph_height", 36, 20, 80, 2));
    private final NumberSetting maxMs = add(new NumberSetting("max_ms", "sirius_ui.setting.frame_graph_max", 50, 20, 100, 5));
    private final BooleanSetting stats = add(new BooleanSetting("stats", "sirius_ui.setting.frame_graph_stats", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    // Frame times in milliseconds, newest at head - 1
    private final float[] times = new float[SAMPLES];
    private int head, count;
    private long lastNanos;
    private String statText = "";
    private long lastStatUpdate;

    public FrameGraphModule() {
        super("frame_graph", Category.HUD, false, 0.0F, 0.6F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        record();
        Font font = Minecraft.getInstance().font;
        int w = graphWidth.getInt(), h = graphHeight.getInt();
        int statsH = stats.get() ? 11 : 0;
        width = w + 4;
        height = h + 4 + statsH;
        style.box(g, 0, 0, width, height);

        float max = maxMs.getFloat();
        int gx = 2, gy = 2 + statsH;
        // Guide lines at 60 and 30 FPS
        guide(g, gx, gy, w, h, 1000F / 60, max, 0x3055FF55);
        guide(g, gx, gy, w, h, 1000F / 30, max, 0x30FFD84C);

        int bars = Math.min(count, w);
        for (int i = 0; i < bars; i++) {
            float ms = times[Math.floorMod(head - 1 - i, SAMPLES)];
            int bh = Math.max(1, Math.min(h, Math.round(ms / max * h)));
            int color = ms <= 1000F / 60 + 0.5F ? 0xC04CC86E : ms <= 1000F / 30 ? 0xC0E0B84C : 0xC0E05555;
            int x = gx + w - 1 - i;
            g.fill(x, gy + h - bh, x + 1, gy + h, color);
        }

        if (stats.get()) {
            long now = System.currentTimeMillis();
            if (now - lastStatUpdate > 500) {
                statText = buildStats();
                lastStatUpdate = now;
            }
            g.text(font, statText, 2, 2, style.textColor.get(), true);
        }
    }

    private static void guide(GuiGraphicsExtractor g, int x, int y, int w, int h, float ms, float max, int color) {
        if (ms > max) return;
        int ly = y + h - Math.round(ms / max * h);
        g.fill(x, ly, x + w, ly + 1, color);
    }

    private void record() {
        long now = System.nanoTime();
        if (lastNanos != 0) {
            float ms = (now - lastNanos) / 1_000_000F;
            // A long pause (menu, loading) isn't a frame worth showing
            if (ms < 1000F) {
                times[head] = ms;
                head = (head + 1) % SAMPLES;
                count = Math.min(SAMPLES, count + 1);
            }
        }
        lastNanos = now;
    }

    private String buildStats() {
        if (count == 0) return "-";
        float[] copy = new float[count];
        float sum = 0;
        for (int i = 0; i < count; i++) {
            copy[i] = times[Math.floorMod(head - 1 - i, SAMPLES)];
            sum += copy[i];
        }
        Arrays.sort(copy);
        float avg = sum / count;
        // 1% low: average of the slowest 1% of frames
        int n = Math.max(1, count / 100);
        float slow = 0;
        for (int i = count - n; i < count; i++) slow += copy[i];
        slow /= n;
        return String.format(Locale.ROOT, "%.1f ms  avg %d  1%% %d", avg, Math.round(1000 / avg), Math.round(1000 / slow));
    }
}
