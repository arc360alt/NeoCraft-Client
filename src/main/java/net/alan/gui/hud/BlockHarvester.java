package net.alan.gui.hud;

import net.alan.gui.hud.module.TreeHarvesterModule;
import net.alan.gui.hud.module.VeinMinerModule;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Vein Miner / Tree Harvester. Runs on the integrated (singleplayer) server only, for the world's owner, after
 * they break a block while crouching. Every extra block is broken through vanilla's normal
 * {@code ServerPlayerGameMode.destroyBlock}, so drops, ore XP, tool durability, hunger and stats all apply.
 * On a dedicated server this code never runs: the mod is client-only and isn't installed there.
 */
public final class BlockHarvester {
    // Blocks broken by the harvester also fire the break event; this stops them from chaining further
    private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);

    private BlockHarvester() {}

    public static void register() {
        PlayerBlockBreakEvents.AFTER.register(BlockHarvester::afterBreak);
    }

    private static void afterBreak(Level level, net.minecraft.world.entity.player.Player player, BlockPos pos,
                                   BlockState state, net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        if (BUSY.get() || level.isClientSide()) return;
        if (!(player instanceof ServerPlayer serverPlayer) || !serverPlayer.isShiftKeyDown()) return;
        if (!(level.getServer() instanceof IntegratedServer server) || !server.isSingleplayerOwner(serverPlayer.nameAndId())) return;

        if (ClientModules.active("vein_miner") && isOre(state)) {
            VeinMinerModule m = ClientModules.get("vein_miner");
            if (m.requirePickaxe() && !serverPlayer.getMainHandItem().is(ItemTags.PICKAXES)) return;
            if (!serverPlayer.hasCorrectToolForDrops(state)) return;
            List<BlockPos> blocks = collect(level, pos, s -> sameOre(state, s), m.maxBlocks());
            List<BlockPos> broken = breakAll(serverPlayer, pos, blocks, m.protectTool(), s -> serverPlayer.hasCorrectToolForDrops(s));
            if (m.gatherDrops()) gatherDrops(level, pos, broken);
        } else if (ClientModules.active("tree_harvester") && state.is(BlockTags.LOGS)) {
            TreeHarvesterModule m = ClientModules.get("tree_harvester");
            if (m.requireAxe() && !serverPlayer.getMainHandItem().is(ItemTags.AXES)) return;
            Block log = state.getBlock();
            List<BlockPos> blocks = collect(level, pos, s -> s.is(log), m.maxBlocks());
            if (m.onlyNaturalTrees() && !touchesNaturalLeaves(level, pos, blocks)) return;
            List<BlockPos> broken = breakAll(serverPlayer, pos, blocks, m.protectTool(), s -> true);
            if (m.breakLeaves()) {
                List<BlockPos> logs = new ArrayList<>(broken);
                logs.add(pos);
                broken.addAll(breakLeaves(level, serverPlayer, logs));
            }
            if (m.gatherDrops()) gatherDrops(level, pos, broken);
        }
    }

    private static boolean isOre(BlockState state) {
        if (state.is(ConventionalBlockTags.ORES)) return true;
        String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        return path.endsWith("_ore");
    }

    /** Same ore, treating stone and deepslate variants (iron_ore / deepslate_iron_ore) as one vein. */
    private static boolean sameOre(BlockState original, BlockState other) {
        if (other.getBlock() == original.getBlock()) return true;
        return isOre(other) && oreKey(other).equals(oreKey(original));
    }

    private static String oreKey(BlockState state) {
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace() + ":" + id.getPath().replace("deepslate_", "");
    }

    /** Connected matching blocks (including diagonals) around {@code origin}, nearest first, up to {@code max}. */
    private static List<BlockPos> collect(Level level, BlockPos origin, java.util.function.Predicate<BlockState> matches, int max) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> found = new ArrayList<>();
        seen.add(origin);
        queue.add(origin);
        while (!queue.isEmpty() && found.size() < max) {
            BlockPos current = queue.poll();
            for (BlockPos next : BlockPos.betweenClosed(current.offset(-1, -1, -1), current.offset(1, 1, 1))) {
                BlockPos p = next.immutable();
                if (!seen.add(p)) continue;
                if (p.distManhattan(origin) > 64 || !level.isLoaded(p)) continue;
                if (matches.test(level.getBlockState(p))) {
                    found.add(p);
                    queue.add(p);
                    if (found.size() >= max) break;
                }
            }
        }
        found.sort(Comparator.comparingDouble(p -> p.distSqr(origin)));
        return found;
    }

    /** True if the logs touch leaves that grew naturally, so player-built log structures aren't torn down. */
    private static boolean touchesNaturalLeaves(Level level, BlockPos origin, List<BlockPos> logs) {
        List<BlockPos> all = new ArrayList<>(logs);
        all.add(origin);
        for (BlockPos log : all) {
            for (BlockPos near : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
                BlockState s = level.getBlockState(near);
                if (s.is(BlockTags.LEAVES) && (!s.hasProperty(LeavesBlock.PERSISTENT) || !s.getValue(LeavesBlock.PERSISTENT))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Breaks the blocks like the player would (drops, XP, durability); returns the ones actually broken. */
    private static List<BlockPos> breakAll(ServerPlayer player, BlockPos origin, List<BlockPos> blocks, boolean protectTool,
                                           java.util.function.Predicate<BlockState> canHarvest) {
        List<BlockPos> broken = new ArrayList<>();
        BUSY.set(true);
        try {
            for (BlockPos p : blocks) {
                ItemStack tool = player.getMainHandItem();
                if (protectTool && tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 1) break;
                BlockState s = player.level().getBlockState(p);
                if (s.isAir() || !canHarvest.test(s)) continue;
                if (player.gameMode.destroyBlock(p)) broken.add(p);
            }
        } finally {
            BUSY.set(false);
        }
        return broken;
    }

    /**
     * Breaks the natural leaves belonging to the felled tree: leaves reachable from its logs within the
     * distance natural leaves can be from a log (6). They drop their normal loot (saplings, sticks, apples)
     * but are broken without the tool, so the axe takes no damage.
     */
    private static List<BlockPos> breakLeaves(Level level, ServerPlayer player, List<BlockPos> logs) {
        List<BlockPos> broken = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>(logs);
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        java.util.Map<BlockPos, Integer> depth = new java.util.HashMap<>();
        for (BlockPos log : logs) { queue.add(log); depth.put(log, 0); }
        while (!queue.isEmpty() && broken.size() < 1024) {
            BlockPos current = queue.poll();
            int d = depth.get(current);
            if (d >= 6) continue;
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
                BlockPos next = current.relative(dir);
                if (!seen.add(next) || !level.isLoaded(next)) continue;
                BlockState s = level.getBlockState(next);
                if (!s.is(BlockTags.LEAVES)) continue;
                if (s.hasProperty(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.PERSISTENT)) continue;
                depth.put(next, d + 1);
                queue.add(next);
                BUSY.set(true);
                try {
                    if (level.destroyBlock(next, true, player)) broken.add(next);
                } finally {
                    BUSY.set(false);
                }
            }
        }
        return broken;
    }

    /**
     * Moves the items and XP the harvest just dropped to the block the player broke. Only entities spawned this
     * tick (tickCount 0) around the broken blocks are moved, so nothing that was already lying there is touched.
     */
    private static void gatherDrops(Level level, BlockPos origin, List<BlockPos> broken) {
        if (broken.isEmpty()) return;
        net.minecraft.world.phys.AABB area = new net.minecraft.world.phys.AABB(origin);
        for (BlockPos p : broken) area = area.minmax(new net.minecraft.world.phys.AABB(p));
        area = area.inflate(1.5);
        double x = origin.getX() + 0.5, y = origin.getY() + 0.25, z = origin.getZ() + 0.5;
        for (net.minecraft.world.entity.Entity e : level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, area,
                e -> e.tickCount == 0 && (e instanceof net.minecraft.world.entity.item.ItemEntity
                        || e instanceof net.minecraft.world.entity.ExperienceOrb))) {
            e.setPos(x, y, z);
            e.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        }
    }
}
