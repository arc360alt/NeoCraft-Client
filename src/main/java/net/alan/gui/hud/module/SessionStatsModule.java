package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.SessionTracker;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.List;

/** Blocks mined, mobs killed, distance travelled and deaths since you joined the world. */
public class SessionStatsModule extends HudModule {
    private final BooleanSetting blocks = add(new BooleanSetting("blocks", "sirius_ui.setting.show_blocks_mined", true));
    private final BooleanSetting kills = add(new BooleanSetting("kills", "sirius_ui.setting.show_kills", true));
    private final BooleanSetting distance = add(new BooleanSetting("distance", "sirius_ui.setting.show_distance", true));
    private final BooleanSetting deaths = add(new BooleanSetting("deaths", "sirius_ui.setting.show_deaths", true));
    private final ColorSetting labelColor = add(new ColorSetting("label_color", "sirius_ui.setting.label_color", 0xFF8A93A3));
    private final BoxStyle style = new BoxStyle(this, this::add);

    public SessionStatsModule() {
        super("session_stats", Category.HUD, false, 0F, 0.35F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        boolean live = Minecraft.getInstance().level != null;
        List<String[]> rows = new ArrayList<>();
        if (blocks.get()) rows.add(new String[]{"sirius_ui.session_stats.blocks", live ? String.valueOf(SessionTracker.blocksMined()) : "128"});
        if (kills.get()) rows.add(new String[]{"sirius_ui.session_stats.kills", live ? String.valueOf(SessionTracker.kills()) : "7"});
        if (distance.get()) rows.add(new String[]{"sirius_ui.session_stats.distance", formatDistance(live ? SessionTracker.distance() : 2450)});
        if (deaths.get()) rows.add(new String[]{"sirius_ui.session_stats.deaths", live ? String.valueOf(SessionTracker.deaths()) : "1"});
        if (rows.isEmpty() || (!live && !preview)) { width = 40; height = 12; return; }

        Font font = Minecraft.getInstance().font;
        int labelW = 0, valueW = 0;
        for (String[] r : rows) {
            labelW = Math.max(labelW, font.width(I18n.get(r[0])));
            valueW = Math.max(valueW, font.width(r[1]));
        }
        width = 4 + labelW + 8 + valueW + 4;
        height = rows.size() * 10 + 5;
        style.box(g, 0, 0, width, height);
        int y = 3;
        for (String[] r : rows) {
            g.text(font, I18n.get(r[0]), 4, y, labelColor.get(), true);
            g.text(font, r[1], width - 4 - font.width(r[1]), y, style.textColor.get(), true);
            y += 10;
        }
    }

    private static String formatDistance(double blocks) {
        return blocks >= 1000 ? String.format("%.1f km", blocks / 1000) : Math.round(blocks) + " m";
    }
}
