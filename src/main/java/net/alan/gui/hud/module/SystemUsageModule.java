package net.alan.gui.hud.module;

import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

/**
 * CPU, GPU and memory use in one readout. Values are sampled once a second; GPU use comes from
 * Minecraft's own frame timing (the number F3 shows).
 */
public class SystemUsageModule extends TextModule {
    private static final long SAMPLE_MS = 1000;

    private final BooleanSetting showCpu = add(new BooleanSetting("show_cpu", "sirius_ui.setting.show_cpu", true));
    private final ChoiceSetting cpuMode = add(new ChoiceSetting("cpu_mode", "sirius_ui.setting.cpu_mode", "game", "game", "system"));
    private final BooleanSetting showGpu = add(new BooleanSetting("show_gpu", "sirius_ui.setting.show_gpu", true));
    private final BooleanSetting showMemory = add(new BooleanSetting("show_memory", "sirius_ui.setting.show_memory", true));
    // Same id as the old Memory module's setting, so its choice carries over
    private final ChoiceSetting memoryFormat = add(new ChoiceSetting("format", "sirius_ui.setting.memory_format", "percent", "percent", "mb"));
    private final BooleanSetting showSystemRam = add(new BooleanSetting("show_system_ram", "sirius_ui.setting.show_system_ram", false));
    private final ChoiceSetting layout = add(new ChoiceSetting("layout", "sirius_ui.setting.layout", "vertical", "vertical", "horizontal"));
    private final BooleanSetting loadColors = add(new BooleanSetting("load_colors", "sirius_ui.setting.load_colors", true));

    private final com.sun.management.OperatingSystemMXBean os =
            ManagementFactory.getPlatformMXBean(com.sun.management.OperatingSystemMXBean.class);

    private long lastSample;
    private double cpu = -1, systemCpu = -1;
    private double gpuSum;
    private int gpuSamples;
    private double gpu = -1;

    private record Stat(String label, String value, double load) {}

    public SystemUsageModule() {
        super("system_usage", false, 1F, 0.3F);
    }

    /** Minecraft only measures GPU time while something needs it; see MinecraftGpuMixin. */
    public boolean wantsGpu() {
        return showGpu.get();
    }

    @Override
    public void tick() {
        // Average the per-frame GPU value over the sample window so the number doesn't flicker
        double now = Minecraft.getInstance().getGpuUtilization();
        if (now > 0) {
            gpuSum += Math.min(100, now);
            gpuSamples++;
        }
        long time = System.currentTimeMillis();
        if (time - lastSample < SAMPLE_MS) return;
        lastSample = time;
        cpu = os.getProcessCpuLoad();
        systemCpu = os.getCpuLoad();
        gpu = gpuSamples > 0 ? gpuSum / gpuSamples : -1;
        gpuSum = 0;
        gpuSamples = 0;
    }

    private List<Stat> stats(boolean preview) {
        List<Stat> stats = new ArrayList<>();
        if (showCpu.get()) {
            double load = preview ? 0.23 : cpuMode.is("system") ? systemCpu : cpu;
            stats.add(new Stat(I18n.get("sirius_ui.system_usage.cpu"), load < 0 ? "…" : percent(load * 100), load));
        }
        if (showGpu.get()) {
            double load = preview ? 0.41 : gpu / 100;
            stats.add(new Stat(I18n.get("sirius_ui.system_usage.gpu"), load < 0 ? "…" : percent(load * 100), load));
        }
        if (showMemory.get()) {
            Runtime rt = Runtime.getRuntime();
            long used = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
            long max = rt.maxMemory() / (1024 * 1024);
            double load = used / (double) Math.max(1, max);
            String value = memoryFormat.is("mb") ? used + " / " + max + " MB" : percent(load * 100);
            stats.add(new Stat(I18n.get("sirius_ui.system_usage.memory"), value, load));
        }
        if (showSystemRam.get()) {
            long total = os.getTotalMemorySize();
            long used = total - os.getFreeMemorySize();
            double load = used / (double) Math.max(1, total);
            String value = memoryFormat.is("mb")
                    ? String.format("%.1f / %.1f GB", used / 1073741824.0, total / 1073741824.0)
                    : percent(load * 100);
            stats.add(new Stat(I18n.get("sirius_ui.system_usage.system_ram"), value, load));
        }
        return stats;
    }

    private static String percent(double value) {
        return Math.round(Math.max(0, value)) + "%";
    }

    /** Green when idle, yellow when busy, red when near the limit. */
    private int valueColor(double load) {
        if (!loadColors.get() || load < 0) return textColor.get();
        return load < 0.6 ? 0xFF4CC86E : load < 0.85 ? 0xFFE0C04C : 0xFFE05555;
    }

    @Override
    protected String value() {
        return "";
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        boolean live = Minecraft.getInstance().level != null;
        if (!live && !preview) return;
        List<Stat> stats = stats(!live);
        if (stats.isEmpty()) {
            width = 40;
            height = 12;
            return;
        }

        Font font = Minecraft.getInstance().font;
        String open = brackets.is("square") ? "[" : brackets.is("round") ? "(" : "";
        String close = brackets.is("square") ? "]" : brackets.is("round") ? ")" : "";
        boolean box = background.get();
        int pad = box ? 4 : 0;
        boolean vertical = layout.is("vertical");
        String separator = "  ";

        // Measure: each stat is "[Label: value]"
        int[] widths = new int[stats.size()];
        int total = 0, widest = 0;
        for (int i = 0; i < stats.size(); i++) {
            Stat s = stats.get(i);
            String label = showLabel.get() ? s.label() + ": " : "";
            widths[i] = font.width(open + label) + font.width(s.value() + close);
            widest = Math.max(widest, widths[i]);
            total += widths[i] + (i > 0 ? font.width(separator) : 0);
        }
        int lineH = font.lineHeight + 1;
        width = (vertical ? widest : total) + pad * 2;
        height = (vertical ? stats.size() * lineH - 1 : lineH - 1) - 1 + (box ? 6 : 0);
        if (box) net.alan.gui.theme.Theme.box(g, 0, 0, width, height, net.alan.gui.theme.Theme.hud(backgroundColor.get()));

        int x = pad, y = box ? 3 : 0;
        for (int i = 0; i < stats.size(); i++) {
            Stat s = stats.get(i);
            String labelPart = open + (showLabel.get() ? s.label() + ": " : "");
            g.text(font, labelPart, x, y, labelColor.get(), shadow.get());
            g.text(font, s.value() + close, x + font.width(labelPart), y, valueColor(s.load()), shadow.get());
            if (vertical) {
                y += lineH;
            } else {
                x += widths[i] + font.width(separator);
            }
        }
    }
}
