package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.screen.WaypointsScreen;
import net.alan.gui.hud.setting.ActionSetting;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.alan.gui.hud.waypoint.Waypoint;
import net.alan.gui.hud.waypoint.WaypointStore;
import net.alan.gui.util.McCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

import java.util.List;

/**
 * Named spots per world/server: markers in the world (drawn on the HUD, so they show through walls),
 * dots on the minimap and ticks on the compass, plus an automatic "Last Death" waypoint.
 */
public class WaypointsModule extends HudModule {
    public static KeyMapping addKey;
    public static KeyMapping listKey;

    private final ActionSetting manage = add(new ActionSetting("manage", "sirius_ui.setting.waypoints_manage",
            "sirius_ui.waypoints.open", from -> McCompat.setScreen(new WaypointsScreen(from))));
    public final BooleanSetting inWorld = add(new BooleanSetting("in_world", "sirius_ui.setting.waypoints_in_world", true));
    private final BooleanSetting showDistance = add(new BooleanSetting("show_distance", "sirius_ui.setting.show_distance", true));
    private final NumberSetting maxDistance = add(new NumberSetting("max_distance", "sirius_ui.setting.waypoints_max_distance", 0, 0, 10000, 100));
    private final NumberSetting markerScale = add(new NumberSetting("marker_scale", "sirius_ui.setting.waypoints_marker_scale", 1, 0.5, 2, 0.1));
    public final BooleanSetting onMinimap = add(new BooleanSetting("on_minimap", "sirius_ui.setting.waypoints_minimap", true));
    public final BooleanSetting onCompass = add(new BooleanSetting("on_compass", "sirius_ui.setting.waypoints_compass", true));
    private final BooleanSetting deathPoint = add(new BooleanSetting("death_point", "sirius_ui.setting.waypoints_death", true));

    private boolean wasDead;

    public WaypointsModule() {
        super("waypoints", Category.UTILITY, true);
    }

    @Override public boolean hasHud() { return false; }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            wasDead = false;
            return;
        }
        boolean dead = player.isDeadOrDying();
        if (dead && !wasDead && deathPoint.get()) {
            BlockPos p = player.blockPosition();
            WaypointStore.setDeath(p.getX(), p.getY(), p.getZ(), mc.level.dimension().identifier().toString());
        }
        wasDead = dead;
    }

    /** Hotkey: drop a waypoint where the player stands. */
    public static void addHere() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        BlockPos p = mc.player.blockPosition();
        String name = WaypointStore.nextName();
        WaypointStore.add(new Waypoint(name, p.getX(), p.getY(), p.getZ(),
                mc.level.dimension().identifier().toString(), WaypointStore.nextColor()));
        mc.player.sendOverlayMessage(Component.translatable("sirius_ui.waypoints.added", name, p.getX(), p.getY(), p.getZ()));
    }

    // ---- in-world markers ----

    @Override
    public void renderOverlay(GuiGraphicsExtractor g, float delta) {
        if (!inWorld.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        List<Waypoint> list = WaypointStore.inDimension();
        if (list.isEmpty()) return;

        Camera camera = McCompat.mainCamera();
        if (!camera.isInitialized()) return;
        Vec3 cam = camera.position();
        Vector3fc forward = camera.forwardVector(), up = camera.upVector(), left = camera.leftVector();
        int w = g.guiWidth(), h = g.guiHeight();
        double tanHalf = Math.tan(Math.toRadians(camera.getFov()) / 2.0);
        double aspect = w / (double) h;
        double max = maxDistance.get();
        Font font = mc.font;
        float s = markerScale.getFloat();

        for (Waypoint wp : list) {
            double rx = wp.x + 0.5 - cam.x, ry = wp.y + 1.0 - cam.y, rz = wp.z + 0.5 - cam.z;
            double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
            if (max > 0 && dist > max) continue;
            double depth = rx * forward.x() + ry * forward.y() + rz * forward.z();
            if (depth < 0.1) continue;
            double right = -(rx * left.x() + ry * left.y() + rz * left.z());
            double upward = rx * up.x() + ry * up.y() + rz * up.z();
            double ndcX = right / (depth * tanHalf * aspect);
            double ndcY = upward / (depth * tanHalf);
            if (Math.abs(ndcX) > 1.1 || Math.abs(ndcY) > 1.1) continue;
            float sx = (float) ((ndcX + 1) / 2 * w);
            float sy = (float) ((1 - ndcY) / 2 * h);

            g.pose().pushMatrix();
            g.pose().translate(sx, sy);
            g.pose().scale(s, s);
            diamond(g, 0, 0, wp.color);
            String label = wp.name;
            int lw = font.width(label);
            g.fill(-lw / 2 - 2, -16, lw / 2 + 2, -6, 0x90000000);
            g.text(font, label, -lw / 2, -15, wp.color, true);
            if (showDistance.get()) {
                String d = dist >= 1000 ? String.format(java.util.Locale.ROOT, "%.1fk m", dist / 1000) : Math.round(dist) + " m";
                int dw = font.width(d);
                g.text(font, d, -dw / 2, 7, 0xFFE0E4EA, true);
            }
            g.pose().popMatrix();
        }
    }

    /** A 7px diamond with a dark outline, centred on (cx, cy). Shared with the minimap and compass. */
    public static void diamond(GuiGraphicsExtractor g, int cx, int cy, int color) {
        for (int r = -4; r <= 4; r++) {
            int half = 4 - Math.abs(r);
            g.fill(cx - half, cy + r, cx + half + 1, cy + r + 1, 0xFF000000);
        }
        for (int r = -3; r <= 3; r++) {
            int half = 3 - Math.abs(r);
            g.fill(cx - half, cy + r, cx + half + 1, cy + r + 1, color);
        }
    }

    /** Small diamond for tight spaces (minimap, compass). */
    public static void smallDiamond(GuiGraphicsExtractor g, int cx, int cy, int color) {
        g.fill(cx - 1, cy - 2, cx + 2, cy + 3, 0xFF000000);
        g.fill(cx - 2, cy - 1, cx + 3, cy + 2, 0xFF000000);
        g.fill(cx, cy - 1, cx + 1, cy + 2, color);
        g.fill(cx - 1, cy, cx + 2, cy + 1, color);
    }
}
