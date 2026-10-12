package net.alan.gui.data.source;

import net.alan.gui.data.DynamicListData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ServerListDataSource {
    private static final Logger LOGGER = LoggerFactory.getLogger(ServerListDataSource.class);
    // Pings resolve DNS and open connections, so they run off the render thread like vanilla's
    private static final ExecutorService PING_EXECUTOR = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "SIRIUS Ui server pinger");
        thread.setDaemon(true);
        return thread;
    });
    private static final ServerStatusPinger PINGER = new ServerStatusPinger();
    // Ping results by server address; the server list itself is re-read from disk on every load
    private static final Map<String, ServerData> STATUS_CACHE = new ConcurrentHashMap<>();
    private static Runnable pingListener;

    public static List<DynamicListData> load() {
        List<DynamicListData> list = new ArrayList<>();
        try {
            Minecraft mc = Minecraft.getInstance();
            ServerList serverList = new ServerList(mc);
            serverList.load();
            for (int i = 0; i < serverList.size(); i++) {
                ServerData s = statusFor(serverList.get(i));
                String description = buildServerDescription(s);
                DynamicListData.Builder builder = new DynamicListData.Builder(String.valueOf(i), s.name)
                        .description(description)
                        .iconPath(null)
                        .actionType("join_server")
                        .joinable(true)
                        .canEdit(true)
                        .canDelete(true)
                        .canRecreate(false)
                        .isLan(false)
                        .ping(s.ping)
                        .isOnline(s.ping >= 0L && s.state() == ServerData.State.SUCCESSFUL);

                if (s.motd != null) {
                    builder.motd(s.motd.getString());
                }
                if (s.players != null) {
                    builder.onlinePlayers(s.players.online());
                }

                list.add(builder.build());
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load server list", e);
        }
        return list;
    }

    /** Returns the cached status entry for a server, starting a ping the first time it is seen. */
    private static ServerData statusFor(ServerData fromDisk) {
        ServerData cached = STATUS_CACHE.get(fromDisk.ip);
        if (cached != null) {
            cached.name = fromDisk.name;
            return cached;
        }
        STATUS_CACHE.put(fromDisk.ip, fromDisk);
        startPing(fromDisk);
        return fromDisk;
    }

    private static void startPing(ServerData data) {
        Minecraft mc = Minecraft.getInstance();
        data.setState(ServerData.State.PINGING);
        data.motd = Component.translatable("multiplayer.status.pinging");
        data.ping = -1L;
        PING_EXECUTOR.execute(() -> {
            try {
                PINGER.pingServer(data, () -> {}, () -> mc.execute(ServerListDataSource::notifyPingFinished),
                        EventLoopGroupHolder.remote(mc.options.useNativeTransport()));
            } catch (Exception e) {
                LOGGER.warn("Failed to ping server: {} ({})", data.name, data.ip);
                data.setState(ServerData.State.UNREACHABLE);
                data.motd = Component.translatable("multiplayer.status.cannot_connect");
                mc.execute(ServerListDataSource::notifyPingFinished);
            }
        });
    }

    private static void notifyPingFinished() {
        if (pingListener != null) pingListener.run();
    }

    /** Called every client tick; vanilla's pinger only processes responses when ticked. */
    public static void tick() {
        PINGER.tick();
    }

    private static String buildServerDescription(ServerData data) {
        StringBuilder sb = new StringBuilder();
        if (data.ping >= 0L && data.state() == ServerData.State.SUCCESSFUL) {
            sb.append(data.ping).append("ms");
        }
        if (data.players != null) {
            if (sb.length() > 0) sb.append("  ");
            sb.append(data.players.online()).append("/").append(data.players.max());
        }
        if (data.motd != null && !data.motd.getString().isEmpty()) {
            if (sb.length() > 0) sb.append("  ");
            sb.append(data.motd.getString().replace('\n', ' '));
        } else if (data.ip != null && !data.ip.isEmpty()) {
            if (sb.length() > 0) sb.append("  ");
            sb.append(data.ip);
        }
        return sb.toString();
    }

    /**
     * Re-pings every server. {@code onUpdate} runs on the render thread each time a ping finishes
     * (and once immediately) so lists can refresh as results come in.
     */
    public static void pingServers(Runnable onUpdate) {
        pingListener = onUpdate;
        PINGER.removeAll();
        STATUS_CACHE.clear();
        if (onUpdate != null) onUpdate.run();
    }

    /** Lists showing servers register here so they refresh as pings complete. */
    public static void setPingListener(Runnable listener) {
        pingListener = listener;
    }
}
