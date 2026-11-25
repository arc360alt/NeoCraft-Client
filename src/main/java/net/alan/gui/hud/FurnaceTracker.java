package net.alan.gui.hud;

import net.alan.gui.client.mixin.AbstractFurnaceBlockEntityAccessor;
import net.alan.gui.client.mixin.AbstractFurnaceMenuAccessor;
import net.alan.gui.util.McCompat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What furnaces, smokers and blast furnaces are doing, for the "What Am I Looking At" overlay.
 * In singleplayer it asks the integrated server (on its own thread); on servers, where the client
 * can't see inside, it remembers what the furnace showed the last time you opened it.
 */
public final class FurnaceTracker {
    /** Contents and timers of one furnace. Times in ticks; {@code gameTime} is when it was read. */
    public record Snapshot(ItemStack input, ItemStack fuel, ItemStack output,
                           int litTime, int litDuration, int cookProgress, int cookTotal,
                           long gameTime) {}

    private record Key(ResourceKey<Level> dimension, BlockPos pos) {}

    private static final Map<Key, Snapshot> SNAPSHOTS = new ConcurrentHashMap<>();
    private static final Map<Key, Long> REQUESTED = new ConcurrentHashMap<>();
    /** Block the player last right-clicked: the furnace a furnace screen belongs to. */
    private static Key lastUsed;

    private FurnaceTracker() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world.isClientSide() && player == Minecraft.getInstance().player) {
                lastUsed = new Key(world.dimension(), hit.getBlockPos().immutable());
            }
            return InteractionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(FurnaceTracker::tick);
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null) {
            SNAPSHOTS.clear();
            REQUESTED.clear();
            lastUsed = null;
            return;
        }
        // While a furnace screen is open, remember what it shows
        if (lastUsed != null && McCompat.getScreen() instanceof AbstractFurnaceScreen<?> screen
                && screen.getMenu() instanceof AbstractFurnaceMenu menu
                && lastUsed.dimension().equals(mc.level.dimension())) {
            ContainerData d = ((AbstractFurnaceMenuAccessor) menu).sirius$getData();
            SNAPSHOTS.put(lastUsed, new Snapshot(
                    menu.getSlot(0).getItem().copy(), menu.getSlot(1).getItem().copy(), menu.getSlot(2).getItem().copy(),
                    d.get(AbstractFurnaceBlockEntity.DATA_LIT_TIME), d.get(AbstractFurnaceBlockEntity.DATA_LIT_DURATION),
                    d.get(AbstractFurnaceBlockEntity.DATA_COOKING_PROGRESS), d.get(AbstractFurnaceBlockEntity.DATA_COOKING_TOTAL_TIME),
                    mc.level.getGameTime()));
        }
    }

    /**
     * Latest known state of the furnace at {@code pos}, or null if it was never seen. In singleplayer this
     * also asks the server for a fresh reading (at most every 5 ticks), which shows up a tick later.
     */
    public static Snapshot get(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Key key = new Key(mc.level.dimension(), pos.immutable());
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            long now = mc.level.getGameTime();
            Long last = REQUESTED.get(key);
            if (last == null || now - last >= 5 || now < last) {
                REQUESTED.put(key, now);
                server.execute(() -> readFromServer(server, key));
            }
        }
        return SNAPSHOTS.get(key);
    }

    /** Runs on the server thread. */
    private static void readFromServer(IntegratedServer server, Key key) {
        ServerLevel level = server.getLevel(key.dimension());
        if (level == null) return;
        BlockEntity be = level.getBlockEntity(key.pos());
        if (!(be instanceof AbstractFurnaceBlockEntity furnace)) {
            SNAPSHOTS.remove(key);
            return;
        }
        ContainerData d = ((AbstractFurnaceBlockEntityAccessor) furnace).sirius$getDataAccess();
        SNAPSHOTS.put(key, new Snapshot(
                furnace.getItem(0).copy(), furnace.getItem(1).copy(), furnace.getItem(2).copy(),
                d.get(AbstractFurnaceBlockEntity.DATA_LIT_TIME), d.get(AbstractFurnaceBlockEntity.DATA_LIT_DURATION),
                d.get(AbstractFurnaceBlockEntity.DATA_COOKING_PROGRESS), d.get(AbstractFurnaceBlockEntity.DATA_COOKING_TOTAL_TIME),
                level.getGameTime()));
    }

    /** True when the snapshot is a live reading rather than a memory from the last time it was opened. */
    public static boolean isLive() {
        return Minecraft.getInstance().getSingleplayerServer() != null;
    }
}
