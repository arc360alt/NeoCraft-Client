package net.alan.gui.hud.module;

import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/** Your computer's clock. */
public class RealTimeModule extends TextModule {
    private final BooleanSetting twelveHour = add(new BooleanSetting("twelve_hour", "sirius_ui.setting.twelve_hour", false));
    private final BooleanSetting seconds = add(new BooleanSetting("seconds", "sirius_ui.setting.show_seconds", false));
    private final ChoiceSetting clockStyle = add(new ChoiceSetting("clock_style", "sirius_ui.setting.clock_style", "digital", "digital", "analog"));
    private final BooleanSetting date = add(new BooleanSetting("date", "sirius_ui.setting.show_date", false));
    private final ColorSetting handColor = add(new ColorSetting("hand_color", "sirius_ui.setting.hand_color", 0xFFFF5C5C));

    public RealTimeModule() {
        super("real_time", false, 1F, 0F);
    }

    @Override
    protected String value() {
        String pattern = (twelveHour.get() ? "h:mm" : "HH:mm") + (seconds.get() ? ":ss" : "") + (twelveHour.get() ? " a" : "");
        String time = LocalTime.now().format(DateTimeFormatter.ofPattern(pattern));
        return date.get() ? LocalDate.now().format(DateTimeFormatter.ofPattern("d MMM")) + "  " + time : time;
    }

    @Override
    protected String previewValue() {
        return "12:00";
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        if (!clockStyle.is("analog")) {
            super.render(g, delta, preview);
            return;
        }
        if (Minecraft.getInstance().level == null && !preview) return;
        int size = 40, r = size / 2, c = r;
        width = size;
        height = size;
        // Round face
        int bg = net.alan.gui.theme.Theme.hud(backgroundColor.get());
        for (int y = -r; y < r; y++) {
            int half = (int) Math.round(Math.sqrt(r * r - (y + 0.5) * (y + 0.5)));
            if (background.get()) g.fill(c - half, c + y, c + half, c + y + 1, bg);
        }
        for (int h = 0; h < 12; h++) {
            double a = Math.toRadians(h * 30);
            int len = h % 3 == 0 ? 4 : 2;
            line(g, c + Math.sin(a) * (r - 2), c - Math.cos(a) * (r - 2), c + Math.sin(a) * (r - 2 - len), c - Math.cos(a) * (r - 2 - len), labelColor.get());
        }
        LocalTime now = LocalTime.now();
        double sec = now.getSecond() + now.getNano() / 1e9;
        double min = now.getMinute() + sec / 60, hour = now.getHour() % 12 + min / 60;
        hand(g, c, hour * 30, r * 0.5, textColor.get());
        hand(g, c, min * 6, r * 0.75, textColor.get());
        if (seconds.get()) hand(g, c, sec * 6, r * 0.85, handColor.get());
        g.fill(c - 1, c - 1, c + 1, c + 1, handColor.get());
    }

    private static void hand(GuiGraphicsExtractor g, int c, double degrees, double length, int color) {
        double a = Math.toRadians(degrees);
        line(g, c, c, c + Math.sin(a) * length, c - Math.cos(a) * length, color);
    }

    /** A 1px line made of small fills. */
    private static void line(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int color) {
        int steps = (int) Math.ceil(Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)) * 2);
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : i / (double) steps;
            int x = (int) Math.floor(x0 + (x1 - x0) * t), y = (int) Math.floor(y0 + (y1 - y0) * t);
            g.fill(x, y, x + 1, y + 1, color);
        }
    }
}
