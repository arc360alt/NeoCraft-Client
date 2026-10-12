package net.alan.gui.util;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Runs work at the start of the next client tick. Used for actions triggered while a frame is being drawn:
 * running something like "disconnect" mid-frame tears the world down while the rest of that frame still renders
 * it, which crashes world renderers (Sodium, Distant Horizons, ...).
 */
public final class ClientTasks {
    private static final Queue<Runnable> NEXT_TICK = new ArrayDeque<>();

    private ClientTasks() {}

    public static void runNextTick(Runnable task) {
        NEXT_TICK.add(task);
    }

    /** Called at the start of every client tick. */
    public static void run() {
        Runnable task;
        while ((task = NEXT_TICK.poll()) != null) {
            task.run();
        }
    }
}
