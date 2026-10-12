package net.alan.gui.hud;

import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/** Small trackers fed by mixins: clicks per second, server ticks per second and held keys. */
public final class Trackers {
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    // Every key/mouse button currently held in game, whether or not it is bound to anything
    private static final Set<InputConstants.Key> HELD_KEYS = new HashSet<>();

    private static long lastGameTime = -1;
    private static long lastRealTime;
    private static double tps = 20.0;

    private Trackers() {}

    public static void leftClick() { LEFT_CLICKS.add(System.currentTimeMillis()); }
    public static void rightClick() { RIGHT_CLICKS.add(System.currentTimeMillis()); }

    public static void setKeyHeld(InputConstants.Key key, boolean held) {
        if (held) HELD_KEYS.add(key); else HELD_KEYS.remove(key);
    }

    public static void releaseAllKeys() { HELD_KEYS.clear(); }

    public static boolean isKeyHeld(InputConstants.Key key) { return HELD_KEYS.contains(key); }

    public static int leftCps() { return count(LEFT_CLICKS); }
    public static int rightCps() { return count(RIGHT_CLICKS); }

    private static int count(Deque<Long> clicks) {
        long cutoff = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.peekFirst() < cutoff) clicks.pollFirst();
        return clicks.size();
    }

    /** Called when the server sends the world time (about once per second). */
    public static void onServerTime(long gameTime) {
        long now = System.nanoTime();
        if (lastGameTime >= 0 && gameTime > lastGameTime) {
            double seconds = (now - lastRealTime) / 1_000_000_000.0;
            if (seconds > 0.2) {
                double sample = Math.min(20.0, (gameTime - lastGameTime) / seconds);
                tps = tps * 0.6 + sample * 0.4;
            }
        }
        lastGameTime = gameTime;
        lastRealTime = now;
    }

    public static double tps() { return tps; }

    public static void resetWorld() {
        lastGameTime = -1;
        tps = 20.0;
    }
}
