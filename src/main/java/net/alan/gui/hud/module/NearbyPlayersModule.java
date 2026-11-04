package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Other players around you, nearest first, with distance and the direction they are in. */
public class NearbyPlayersModule extends HudModule {
    private static final String[] ARROWS = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};

    private final NumberSetting range = add(new NumberSetting("range", "sirius_ui.setting.range", 64, 8, 256, 8));
    private final NumberSetting maxShown = add(new NumberSetting("max", "sirius_ui.setting.max_shown", 5, 1, 15, 1));
    private final BooleanSetting showDirection = add(new BooleanSetting("direction", "sirius_ui.setting.show_direction", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    private record Row(String name, double distance, String arrow) {}

    public NearbyPlayersModule() {
        super("nearby_players", Category.HUD, false, 0F, 0.5F);
    }

    private List<Row> rows() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        List<Row> rows = new ArrayList<>();
        if (me == null || mc.level == null) return rows;
        for (Player other : mc.level.players()) {
            if (other == me || other.isSpectator()) continue;
            double d = me.distanceTo(other);
            if (d > range.get()) continue;
            double dx = other.getX() - me.getX(), dz = other.getZ() - me.getZ();
            // Angle of the other player relative to where you look; 0 = straight ahead
            double angle = Mth.wrapDegrees(Math.toDegrees(Math.atan2(dz, dx)) - 90 - me.getYRot());
            String arrow = ARROWS[Math.floorMod((int) Math.round(angle / 45.0), 8)];
            rows.add(new Row(other.getName().getString(), d, arrow));
        }
        rows.sort(Comparator.comparingDouble(Row::distance));
        return rows.subList(0, Math.min(rows.size(), maxShown.getInt()));
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        List<Row> rows = rows();
        if (rows.isEmpty()) {
            if (!preview) { width = 60; height = 12; return; }
            rows = List.of(new Row("Steve", 12.4, "↗"), new Row("Alex", 48.0, "←"));
        }
        Font font = Minecraft.getInstance().font;
        int nameW = 0, distW = 0;
        for (Row r : rows) {
            nameW = Math.max(nameW, font.width(r.name()));
            distW = Math.max(distW, font.width(Math.round(r.distance()) + "m"));
        }
        int arrowW = showDirection.get() ? 10 : 0;
        width = 4 + nameW + 8 + distW + arrowW + 4;
        height = rows.size() * 10 + 5;
        style.box(g, 0, 0, width, height);
        int y = 3;
        for (Row r : rows) {
            g.text(font, r.name(), 4, y, style.textColor.get(), true);
            String dist = Math.round(r.distance()) + "m";
            g.text(font, dist, width - 4 - arrowW - font.width(dist), y, 0xFF8A93A3, true);
            if (showDirection.get()) g.text(font, r.arrow(), width - 4 - font.width(r.arrow()), y, 0xFFE0C04C, true);
            y += 10;
        }
    }
}
