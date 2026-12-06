package net.alan.gui.hud.map;

import com.mojang.blaze3d.platform.NativeImage;
import net.alan.gui.hud.waypoint.WaypointStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers the terrain of every chunk the client has loaded this session, so the world map shows all
 * of it and not just what is loaded right now. Terrain is coloured like a vanilla map and kept in
 * 256x256-block regions, each its own texture, per dimension. Cleared when leaving the world.
 */
public final class WorldMapCache {
    public static final int REGION_BLOCKS = 256;
    private static final int REGION_CHUNKS = REGION_BLOCKS / 16;
    /** Regions kept per dimension; the ones farthest from the player are dropped beyond this. */
    private static final int MAX_REGIONS = 96;
    public static final int NO_HEIGHT = Short.MIN_VALUE;

    public static final class Region {
        public final int rx, rz;
        final DynamicTexture texture;
        public final Identifier id;
        final short[] heights = new short[REGION_BLOCKS * REGION_BLOCKS];
        boolean dirty;

        Region(String dim, int rx, int rz) {
            this.rx = rx;
            this.rz = rz;
            // Zeroed, so unexplored parts are transparent
            texture = new DynamicTexture(() -> "neocraft world map", REGION_BLOCKS, REGION_BLOCKS, true);
            String path = "world_map/" + Integer.toHexString(dim.hashCode()) + "/" + (rx & 0xFFFFFFFFL) + "_" + (rz & 0xFFFFFFFFL);
            id = Identifier.fromNamespaceAndPath("sirius_ui", path);
            Minecraft.getInstance().getTextureManager().register(id, texture);
            java.util.Arrays.fill(heights, (short) NO_HEIGHT);
        }

        /** Sends changed pixels to the GPU; call before drawing. */
        public void upload() {
            if (dirty) {
                texture.upload();
                dirty = false;
            }
        }

        void release() {
            Minecraft.getInstance().getTextureManager().release(id);
        }
    }

    private static String worldKey;
    private static final Map<String, Map<Long, Region>> dimensions = new HashMap<>();
    private static int[][] order = new int[0][];
    private static int orderRadius = -1;
    private static int cursor;

    private WorldMapCache() {}

    /** Samples the next {@code budget} chunks around the player, nearest first, round and round. */
    public static void scan(int budget) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            clear();
            return;
        }
        String key = WaypointStore.currentWorldKey();
        if (key == null || !key.equals(worldKey)) {
            clear();
            worldKey = key;
        }
        int radius = Math.max(2, mc.options.renderDistance().get());
        if (radius != orderRadius) buildOrder(radius);
        Map<Long, Region> regions = regions(level);
        int pcx = mc.player.chunkPosition().x(), pcz = mc.player.chunkPosition().z();
        boolean ceiling = level.dimensionType().hasCeiling();
        int playerY = (int) Math.floor(mc.player.getY());
        for (int i = 0; i < budget && order.length > 0; i++) {
            int[] off = order[cursor];
            cursor = (cursor + 1) % order.length;
            LevelChunk chunk = level.getChunkSource().getChunk(pcx + off[0], pcz + off[1], false);
            if (chunk != null) sampleChunk(level, chunk, regions, ceiling, playerY);
        }
        if (regions.size() > MAX_REGIONS) evict(regions, mc.player.getBlockX(), mc.player.getBlockZ());
    }

    /** The regions of the player's dimension. */
    public static Collection<Region> regions() {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? List.of() : regions(level).values();
    }

    public static Region region(int rx, int rz) {
        ClientLevel level = Minecraft.getInstance().level;
        return level == null ? null : regions(level).get(pack(rx, rz));
    }

    /** Height of the surface at a block, if it has been seen; {@link #NO_HEIGHT} otherwise. */
    public static int heightAt(int x, int z) {
        Region r = region(Math.floorDiv(x, REGION_BLOCKS), Math.floorDiv(z, REGION_BLOCKS));
        if (r == null) return NO_HEIGHT;
        return r.heights[Math.floorMod(z, REGION_BLOCKS) * REGION_BLOCKS + Math.floorMod(x, REGION_BLOCKS)];
    }

    public static void clear() {
        for (Map<Long, Region> regions : dimensions.values()) {
            for (Region r : regions.values()) r.release();
        }
        dimensions.clear();
        worldKey = null;
        cursor = 0;
    }

    private static Map<Long, Region> regions(ClientLevel level) {
        return dimensions.computeIfAbsent(level.dimension().identifier().toString(), k -> new HashMap<>());
    }

    private static long pack(int rx, int rz) {
        return ((long) rx << 32) | (rz & 0xFFFFFFFFL);
    }

    /** Chunk offsets within the radius, nearest first, so the area around the player fills in first. */
    private static void buildOrder(int radius) {
        List<int[]> list = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius) list.add(new int[]{dx, dz});
            }
        }
        list.sort((a, b) -> Integer.compare(a[0] * a[0] + a[1] * a[1], b[0] * b[0] + b[1] * b[1]));
        order = list.toArray(new int[0][]);
        orderRadius = radius;
        cursor = 0;
    }

    private static void evict(Map<Long, Region> regions, int px, int pz) {
        List<Region> sorted = new ArrayList<>(regions.values());
        sorted.sort((a, b) -> Double.compare(distSq(b, px, pz), distSq(a, px, pz)));
        for (int i = 0; i < sorted.size() - MAX_REGIONS; i++) {
            Region r = sorted.get(i);
            regions.remove(pack(r.rx, r.rz));
            r.release();
        }
    }

    private static double distSq(Region r, int px, int pz) {
        double cx = (r.rx + 0.5) * REGION_BLOCKS - px, cz = (r.rz + 0.5) * REGION_BLOCKS - pz;
        return cx * cx + cz * cz;
    }

    // ---- sampling, like the minimap: vanilla map colours with north-slope shading ----

    private static void sampleChunk(ClientLevel level, LevelChunk chunk, Map<Long, Region> regions, boolean ceiling, int playerY) {
        int baseX = chunk.getPos().getMinBlockX(), baseZ = chunk.getPos().getMinBlockZ();
        int rx = Math.floorDiv(baseX, REGION_BLOCKS), rz = Math.floorDiv(baseZ, REGION_BLOCKS);
        String dim = level.dimension().identifier().toString();
        Region region = regions.computeIfAbsent(pack(rx, rz), k -> new Region(dim, rx, rz));
        NativeImage pixels = region.texture.getPixels();
        if (pixels == null) return;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        LevelChunk north = level.getChunkSource().getChunk(chunk.getPos().x(), chunk.getPos().z() - 1, false);
        int[] prevHeights = new int[16];
        for (int lx = 0; lx < 16; lx++) {
            prevHeights[lx] = north != null ? surface(north, pos, baseX + lx, baseZ - 1, ceiling, playerY) : Integer.MIN_VALUE;
        }
        int px0 = Math.floorMod(baseX, REGION_BLOCKS), pz0 = Math.floorMod(baseZ, REGION_BLOCKS);
        for (int lz = 0; lz < 16; lz++) {
            for (int lx = 0; lx < 16; lx++) {
                int x = baseX + lx, z = baseZ + lz;
                int y = surface(chunk, pos, x, z, ceiling, playerY);
                pos.set(x, y, z);
                BlockState state = chunk.getBlockState(pos);
                int color;
                if (!state.getFluidState().isEmpty() && state.getMapColor(level, pos) == MapColor.WATER) {
                    int depth = 0;
                    while (depth < 12 && !chunk.getBlockState(pos.set(x, y - depth - 1, z)).getFluidState().isEmpty()) depth++;
                    MapColor.Brightness b = depth > 6 ? MapColor.Brightness.LOW : depth > 2 ? MapColor.Brightness.NORMAL : MapColor.Brightness.HIGH;
                    color = MapColor.WATER.calculateARGBColor(b);
                } else {
                    MapColor mapColor = state.getMapColor(level, pos);
                    int prev = prevHeights[lx];
                    MapColor.Brightness b = prev == Integer.MIN_VALUE || y == prev ? MapColor.Brightness.NORMAL
                            : y > prev ? MapColor.Brightness.HIGH : MapColor.Brightness.LOW;
                    color = mapColor == MapColor.NONE ? 0xFF101114 : mapColor.calculateARGBColor(b);
                }
                prevHeights[lx] = y;
                pixels.setPixel(px0 + lx, pz0 + lz, 0xFF000000 | color);
                region.heights[(pz0 + lz) * REGION_BLOCKS + px0 + lx] = (short) y;
            }
        }
        region.dirty = true;
    }

    private static int surface(LevelChunk chunk, BlockPos.MutableBlockPos pos, int x, int z, boolean ceiling, int playerY) {
        if (!ceiling) return chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
        // Nether: the floor below the player, scanning down from just above their head
        int y = playerY + 1;
        while (y > playerY - 24 && chunk.getBlockState(pos.set(x, y, z)).isAir()) y--;
        int guard = 0;
        while (guard++ < 24 && !chunk.getBlockState(pos.set(x, y + 1, z)).isAir()) y++;
        return y;
    }
}
