package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ChoiceSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.alan.gui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;

/**
 * Top-down map of the loaded world around you, drawn like a vanilla map (block map colours with height
 * shading). The map is sampled into a 128x128 texture a few times a second; the central part of it
 * is shown so that rotating never exposes an empty corner.
 */
public class MinimapModule extends HudModule {
    private static final int RES = 128;
    /** Texture pixels across the visible area; the rest is margin for rotation. */
    private static final int VIEW = 90;
    private static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath("sirius_ui", "minimap");

    private final NumberSetting size = add(new NumberSetting("size", "sirius_ui.setting.size", 90, 48, 180, 2));
    private final NumberSetting zoom = add(new NumberSetting("zoom", "sirius_ui.setting.minimap_zoom", 1, 1, 4, 1));
    private final ChoiceSetting shape = add(new ChoiceSetting("shape", "sirius_ui.setting.minimap_shape", "square", "square", "circle"));
    private final BooleanSetting rotate = add(new BooleanSetting("rotate", "sirius_ui.setting.minimap_rotate", false));
    private final BooleanSetting entities = add(new BooleanSetting("entities", "sirius_ui.setting.minimap_entities", true));
    private final BooleanSetting coords = add(new BooleanSetting("coords", "sirius_ui.setting.show_coordinates", true));
    private final ColorSetting border = add(new ColorSetting("border", "sirius_ui.setting.border_color", 0xFF111318));

    private DynamicTexture texture;
    private int ticksUntilUpdate;
    // World position the texture was sampled around
    private double sampledX, sampledZ;

    public MinimapModule() {
        super("minimap", Category.HUD, false, 1F, 0F);
    }

    // ---- sampling ----

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        if (--ticksUntilUpdate > 0) return;
        boolean ceiling = mc.level.dimensionType().hasCeiling();
        ticksUntilUpdate = ceiling ? 10 : 4;
        if (texture == null) {
            texture = new DynamicTexture(() -> "neocraft minimap", RES, RES, false);
            mc.getTextureManager().register(TEXTURE_ID, texture);
        }
        sample(mc.level, mc.player, ceiling);
        texture.upload();
    }

    private void sample(ClientLevel level, LocalPlayer player, boolean ceiling) {
        int step = zoom.getInt();
        int originX = (int) Math.floor(player.getX()) - RES / 2 * step;
        int originZ = (int) Math.floor(player.getZ()) - RES / 2 * step;
        sampledX = originX + RES / 2.0 * step;
        sampledZ = originZ + RES / 2.0 * step;
        int playerY = (int) Math.floor(player.getY());
        var pixels = texture.getPixels();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

        // Height of the row above, for the north-facing slope shading vanilla maps use
        int[] previousHeights = new int[RES];
        for (int px = 0; px < RES; px++) previousHeights[px] = Integer.MIN_VALUE;

        for (int pz = 0; pz < RES; pz++) {
            for (int px = 0; px < RES; px++) {
                int x = originX + px * step, z = originZ + pz * step;
                LevelChunk chunk = level.getChunkSource().getChunk(x >> 4, z >> 4, false);
                if (chunk == null) {
                    pixels.setPixel(px, pz, 0xFF101114);
                    previousHeights[px] = Integer.MIN_VALUE;
                    continue;
                }
                int y = ceiling ? caveSurface(chunk, pos, x, z, playerY)
                        : chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
                pos.set(x, y, z);
                BlockState state = chunk.getBlockState(pos);
                int color;
                FluidState fluid = state.getFluidState();
                if (!fluid.isEmpty() && state.getMapColor(level, pos) == MapColor.WATER) {
                    // Water gets darker the deeper it is
                    int depth = 0;
                    while (depth < 12 && !chunk.getBlockState(pos.set(x, y - depth - 1, z)).getFluidState().isEmpty()) depth++;
                    MapColor.Brightness b = depth > 6 ? MapColor.Brightness.LOW : depth > 2 ? MapColor.Brightness.NORMAL : MapColor.Brightness.HIGH;
                    color = MapColor.WATER.calculateARGBColor(b);
                } else {
                    MapColor mapColor = state.getMapColor(level, pos);
                    int prev = previousHeights[px];
                    MapColor.Brightness b = prev == Integer.MIN_VALUE || y == prev ? MapColor.Brightness.NORMAL
                            : y > prev ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
                    color = mapColor == MapColor.NONE ? 0xFF101114 : mapColor.calculateARGBColor(b);
                }
                previousHeights[px] = y;
                pixels.setPixel(px, pz, 0xFF000000 | color);
            }
        }
    }

    /** In the Nether: the floor below you, found by scanning down from just above your head. */
    private static int caveSurface(LevelChunk chunk, BlockPos.MutableBlockPos pos, int x, int z, int fromY) {
        int y = fromY + 1;
        while (y > fromY - 24 && chunk.getBlockState(pos.set(x, y, z)).isAir()) y--;
        // Inside a wall: climb to the first air above, so ceilings show as their floor
        int guard = 0;
        while (guard++ < 24 && !chunk.getBlockState(pos.set(x, y + 1, z)).isAir()) y++;
        return y;
    }

    // ---- drawing ----

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        int s = size.getInt();
        boolean showCoords = coords.get();
        width = s;
        height = s + (showCoords ? 11 : 0);
        boolean live = player != null && mc.level != null && texture != null;
        boolean circle = shape.is("circle");
        int half = s / 2;

        // Frame
        if (circle) {
            disc(g, half, half, half + 1, border.get());
        } else {
            Theme.box(g, -1, -1, s + 1, s + 1, border.get());
        }
        if (!live) {
            if (circle) disc(g, half, half, half, 0xFF1E3A26); else g.fill(0, 0, s, s, 0xFF1E3A26);
            if (preview) {
                Font font = mc.font;
                String t = "Minimap";
                g.text(font, t, (s - font.width(t)) / 2, half - 4, 0xFF8A93A3, true);
            }
            return;
        }

        float yaw = player.getYRot();
        double scale = s / (double) VIEW;
        int step = zoom.getInt();
        // Sub-pixel offset of the player since the last sample, so the map scrolls smoothly
        double offX = (player.getX() - sampledX) / step, offZ = (player.getZ() - sampledZ) / step;

        if (circle) {
            // Clip to a circle with thin horizontal scissor bands
            for (int y = 0; y < s; y += 2) {
                double dy = y + 1 - half;
                int w = (int) Math.round(Math.sqrt(Math.max(0, half * half - dy * dy)));
                if (w <= 0) continue;
                g.enableScissor(half - w, y, half + w, Math.min(s, y + 2));
                drawContent(g, mc, player, yaw, scale, step, offX, offZ, half);
                g.disableScissor();
            }
        } else {
            g.enableScissor(0, 0, s, s);
            drawContent(g, mc, player, yaw, scale, step, offX, offZ, half);
            g.disableScissor();
        }

        drawPlayerMarkers(g, mc, player, yaw, s, half, showCoords);
    }

    /** The map texture and entity dots, centred on the player. */
    private void drawContent(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer player, float yaw, double scale,
                             int step, double offX, double offZ, int half) {
        g.pose().pushMatrix();
        g.pose().translate(half, half);
        if (rotate.get()) g.pose().rotate((float) Math.toRadians(180 - yaw));
        g.pose().scale((float) scale, (float) scale);
        g.pose().translate((float) -offX, (float) -offZ);
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE_ID, -RES / 2, -RES / 2, 0, 0, RES, RES, RES, RES);

        if (entities.get()) {
            double range = VIEW / 2.0 * step;
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == player || !(e instanceof LivingEntity)) continue;
                double dx = e.getX() - player.getX(), dz = e.getZ() - player.getZ();
                if (dx * dx + dz * dz > range * range) continue;
                int color = e instanceof Player ? 0xFFFFFFFF : e instanceof Enemy ? 0xFFFF5555 : 0xFF6BE07A;
                float ex = (float) (dx / step + offX), ez = (float) (dz / step + offZ);
                g.fill(Math.round(ex) - 1, Math.round(ez) - 1, Math.round(ex) + 1, Math.round(ez) + 1, color);
            }
        }
        drawWaypoints(g, mc, player, step, offX, offZ);
        g.pose().popMatrix();
    }

    /** Waypoint diamonds; ones beyond the map's range sit on its edge, pointing the way. */
    private void drawWaypoints(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer player, int step, double offX, double offZ) {
        if (!net.alan.gui.hud.ClientModules.active("waypoints")) return;
        WaypointsModule module = net.alan.gui.hud.ClientModules.get("waypoints");
        if (!module.onMinimap.get()) return;
        double edge = VIEW / 2.0 - 4;
        for (net.alan.gui.hud.waypoint.Waypoint w : net.alan.gui.hud.waypoint.WaypointStore.inDimension()) {
            double mx = (w.x + 0.5 - player.getX()) / step, mz = (w.z + 0.5 - player.getZ()) / step;
            double len = Math.sqrt(mx * mx + mz * mz);
            if (len > edge) {
                mx *= edge / len;
                mz *= edge / len;
            }
            WaypointsModule.smallDiamond(g, (int) Math.round(mx + offX), (int) Math.round(mz + offZ), w.color);
        }
    }

    private void drawPlayerMarkers(GuiGraphicsExtractor g, Minecraft mc, LocalPlayer player, float yaw, int s, int half, boolean showCoords) {
        g.pose().pushMatrix();
        g.pose().translate(half, half);
        if (!rotate.get()) g.pose().rotate((float) Math.toRadians(yaw + 180));
        arrow(g, Theme.accent());
        g.pose().popMatrix();

        // North marker
        double northAngle = rotate.get() ? Math.toRadians(180 - yaw) : 0;
        int nx = half + (int) Math.round(Math.sin(northAngle) * (half - 6));
        int ny = half - (int) Math.round(Math.cos(northAngle) * (half - 6));
        g.text(mc.font, "N", nx - 2, ny - 4, 0xFFFFFFFF, true);

        if (showCoords) {
            BlockPos p = player.blockPosition();
            String text = p.getX() + ", " + p.getY() + ", " + p.getZ();
            Font font = mc.font;
            g.text(font, text, (s - font.width(text)) / 2, s + 3, 0xFFE0E4EA, true);
        }
    }

    /** Small arrow pointing up, centred on the origin. */
    private static void arrow(GuiGraphicsExtractor g, int color) {
        for (int row = 0; row < 6; row++) {
            int w = row / 2 + 1;
            g.fill(-w, row - 3, w, row - 2, 0xFF000000);
        }
        for (int row = 0; row < 5; row++) {
            int w = row / 2;
            g.fill(-w, row - 2, w + 1, row - 1, color);
        }
    }

    private static void disc(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
        for (int y = -r; y < r; y++) {
            int w = (int) Math.round(Math.sqrt(r * r - (y + 0.5) * (y + 0.5)));
            g.fill(cx - w, cy + y, cx + w, cy + y + 1, color);
        }
    }
}
