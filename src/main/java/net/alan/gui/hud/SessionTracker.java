package net.alan.gui.hud;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Client-side counters for the combat and session modules: reach and combo of your hits, and blocks
 * mined, mobs killed, distance travelled and deaths since joining the current world.
 */
public final class SessionTracker {
    private static final long COMBO_TIMEOUT_MS = 2000;
    private static final long KILL_CREDIT_MS = 3000;

    private static ClientLevel level;
    private static int blocksMined, kills, deaths;
    private static double distance;
    private static Vec3 lastPos;
    private static boolean wasDead;
    private static int lastHurtTime;

    private static double lastReach = -1;
    private static int combo;
    private static long lastHitTime;
    // The entity you hit last: if it dies shortly after, it counts as your kill
    private static Entity lastTarget;
    private static long lastTargetTime;

    private SessionTracker() {}

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(SessionTracker::tick);
        ClientPlayerBlockBreakEvents.AFTER.register((world, player, pos, state) -> blocksMined++);
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClientSide() && player == Minecraft.getInstance().player) onAttack(player.getEyePosition(), entity);
            return InteractionResult.PASS;
        });
    }

    private static void onAttack(Vec3 eye, Entity target) {
        AABB box = target.getBoundingBox();
        Vec3 closest = new Vec3(clamp(eye.x, box.minX, box.maxX), clamp(eye.y, box.minY, box.maxY), clamp(eye.z, box.minZ, box.maxZ));
        lastReach = eye.distanceTo(closest);
        long now = System.currentTimeMillis();
        combo = now - lastHitTime <= COMBO_TIMEOUT_MS ? combo + 1 : 1;
        lastHitTime = now;
        lastTarget = target;
        lastTargetTime = now;
    }

    /** The entity you hit most recently (may be dead or gone), and when, in System.currentTimeMillis(). */
    public static Entity lastTarget() { return lastTarget; }
    public static long lastTargetTime() { return lastTargetTime; }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    private static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (mc.level != level) {
            // New world or server: a new session
            level = mc.level;
            blocksMined = kills = deaths = 0;
            distance = 0;
            lastPos = null;
            combo = 0;
            lastReach = -1;
            lastTarget = null;
        }
        if (player == null) return;

        Vec3 pos = player.position();
        if (lastPos != null) {
            double step = pos.distanceTo(lastPos);
            if (step < 10) distance += step; // ignore teleports
        }
        lastPos = pos;

        boolean dead = player.isDeadOrDying();
        if (dead && !wasDead) deaths++;
        wasDead = dead;

        // Getting hit breaks your combo
        if (player.hurtTime > lastHurtTime) combo = 0;
        lastHurtTime = player.hurtTime;
        long now = System.currentTimeMillis();
        if (now - lastHitTime > COMBO_TIMEOUT_MS) combo = 0;

        if (lastTarget != null) {
            boolean died = lastTarget instanceof LivingEntity living ? living.isDeadOrDying() : lastTarget.isRemoved();
            if (died) {
                kills++;
                lastTarget = null;
            } else if (now - lastTargetTime > KILL_CREDIT_MS) {
                lastTarget = null;
            }
        }
    }

    public static int blocksMined() { return blocksMined; }
    public static int kills() { return kills; }
    public static int deaths() { return deaths; }
    public static double distance() { return distance; }
    /** Distance of your last hit in blocks, or -1 before the first hit. */
    public static double lastReach() { return lastReach; }
    public static int combo() { return combo; }
}
