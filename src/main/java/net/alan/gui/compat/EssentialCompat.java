package net.alan.gui.compat;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Optional Essential integration. Essential draws its pause menu buttons and multiplayer tabs on top of
 * the vanilla screens, which the JSON layouts replace, so its features are exposed here for layouts to use.
 * Everything goes through reflection: Essential is not a compile dependency and every call is a no-op
 * when it isn't installed.
 */
public final class EssentialCompat {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoCraft Essential");

    private static Boolean loaded;
    // Reflection handles resolved on first use; one failed lookup disables just that feature
    private static final Map<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    // Usernames of invite senders, filled in as Essential's lookups complete
    private static final Map<UUID, String> NAMES = new ConcurrentHashMap<>();
    private static final Set<UUID> PENDING_NAMES = ConcurrentHashMap.newKeySet();

    private EssentialCompat() {}

    /** One world or server a friend has invited the player to. */
    public record Invite(String address, UUID host, String hostName, String worldName, boolean essentialWorld) {}

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = FabricLoader.getInstance().isModLoaded("essential") || classExists("gg.essential.Essential");
        }
        return loaded;
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, EssentialCompat.class.getClassLoader());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- Pause menu ----

    /** Same as Essential's pause menu button: hosts the singleplayer world, or invites friends if already hosting / on a server. */
    public static void hostOrInvite() {
        if (!isLoaded()) return;
        try {
            Class<?> sideBar = Class.forName("gg.essential.gui.menu.RightSideBarNew");
            Object companion = sideBar.getField("Companion").get(null);
            companion.getClass().getMethod("hostOrInviteButtonPressed").invoke(companion);
        } catch (Throwable t) {
            LOGGER.debug("RightSideBarNew.hostOrInviteButtonPressed unavailable, using the modal flow directly", t);
            invokeStatic("gg.essential.gui.sps.InviteOrHostModalFlowKt", "launchInviteOrHostModalFlow");
        }
    }

    public static void openSocialMenu() {
        openEssentialScreen("gg.essential.gui.friends.SocialMenu");
    }

    public static void openWardrobe() {
        openEssentialScreen("gg.essential.gui.wardrobe.Wardrobe");
    }

    /** Opens one of Essential's screens through its GuiUtil, which handles its terms-of-service prompt. */
    private static void openEssentialScreen(String className) {
        if (!isLoaded()) return;
        try {
            Constructor<?> ctor = Class.forName(className).getConstructor();
            Screen screen = (Screen) ctor.newInstance();
            Class<?> guiUtil = Class.forName("gg.essential.util.GuiUtil");
            Object instance = guiUtil.getField("INSTANCE").get(null);
            guiUtil.getMethod("openScreen", Screen.class).invoke(instance, screen);
        } catch (Throwable t) {
            LOGGER.warn("Failed to open Essential screen {}", className, t);
        }
    }

    private static boolean hosting;
    private static boolean guest;
    private static long hostingCheckedAt;

    /** True while the player is hosting their world through Essential. Layouts read this every frame, so it is cached briefly. */
    public static boolean isHosting() {
        if (!isLoaded()) return false;
        long now = System.currentTimeMillis();
        if (now - hostingCheckedAt > 250) {
            hostingCheckedAt = now;
            Object sps = spsManager();
            hosting = sps != null && call(sps, "getLocalSession") != null;
            guest = isEssentialWorldAddress(Minecraft.getInstance().getCurrentServer());
        }
        return hosting;
    }

    /**
     * Whether the player may invite friends from where they are, using Essential's own rule for its invite button:
     * anywhere except as a guest in someone else's Essential-hosted world (only that world's host can invite).
     */
    public static boolean canInvite() {
        if (!isLoaded()) return false;
        isHosting(); // refreshes the cached guest flag
        return !guest;
    }

    private static boolean isEssentialWorldAddress(ServerData server) {
        if (server == null || server.ip == null) return false;
        try {
            Class<?> spsAddress = Class.forName("gg.essential.sps.SpsAddress");
            Object companion = spsAddress.getField("Companion").get(null);
            return companion.getClass().getMethod("parse", String.class).invoke(companion, server.ip) != null;
        } catch (Throwable t) {
            LOGGER.debug("Failed to check for an Essential world address", t);
            return false;
        }
    }

    // ---- Invites ----

    /** Worlds and servers friends have invited the player to, in the order Essential lists them. */
    public static List<Invite> invites() {
        List<Invite> result = new ArrayList<>();
        if (!isLoaded()) return result;
        Map<String, Invite> byAddress = new LinkedHashMap<>();

        // Essential-hosted worlds the player can join (what Essential's own Friends tab shows)
        Object worlds = call(essential(), "getWorldsManager");
        Object sessionsState = call(worlds, "getRemoteSpsSessions");
        Object sessions = call(sessionsState, "getUntracked");
        if (sessions instanceof Collection<?> list) {
            for (Object session : list) {
                Object host = call(session, "getHostUUID");
                if (!(host instanceof UUID hostId)) continue;
                String address = spsAddress(hostId);
                if (address == null) continue;
                Object worldName = call(session, "getWorldName");
                byAddress.putIfAbsent(address, new Invite(address, hostId, nameOf(hostId),
                        worldName instanceof String s ? s : null, true));
            }
        }

        // Invites to regular servers a friend is playing on
        Object social = call(connectionManager(), "getSocialManager");
        if (call(social, "getIncomingServerInvites") instanceof Map<?, ?> serverInvites) {
            for (Map.Entry<?, ?> entry : serverInvites.entrySet()) {
                if (entry.getKey() instanceof UUID from && entry.getValue() instanceof String address && !address.isBlank()) {
                    byAddress.putIfAbsent(address, new Invite(address, from, nameOf(from), null, false));
                }
            }
        }

        result.addAll(byAddress.values());
        return result;
    }

    public static Invite findInvite(String address) {
        for (Invite invite : invites()) {
            if (invite.address().equals(address)) return invite;
        }
        return null;
    }

    /** Joins an invite the way Essential's Friends tab does, so its P2P connection and resource pack handling apply. */
    public static void join(String address, String name, Screen parent) {
        if (!isLoaded() || address == null) return;
        try {
            Class<?> utils = Class.forName("gg.essential.util.MinecraftUtils");
            Object instance = utils.getField("INSTANCE").get(null);
            utils.getMethod("connectToServer", String.class, String.class, ServerData.ServerPackStatus.class, Screen.class)
                    .invoke(instance, name, address, ServerData.ServerPackStatus.PROMPT, parent);
        } catch (Throwable t) {
            // Essential's mixins resolve its world addresses on the vanilla connect path too
            LOGGER.warn("Essential connectToServer unavailable, connecting directly", t);
            ServerData data = new ServerData(name, address, ServerData.Type.OTHER);
            ConnectScreen.startConnecting(parent, Minecraft.getInstance(), ServerAddress.parseString(address), data, false, null);
        }
    }

    /** Signature of the current invites, so open lists can tell when one arrives or expires. */
    public static int invitesHash() {
        if (!isLoaded()) return 0;
        return invites().hashCode();
    }

    private static String nameOf(UUID uuid) {
        String cached = NAMES.get(uuid);
        if (cached != null) return cached;
        if (PENDING_NAMES.add(uuid)) {
            try {
                Method getName = method("gg.essential.util.UuidNameLookup", "getName", UUID.class);
                if (getName != null && getName.invoke(null, uuid) instanceof CompletableFuture<?> future) {
                    future.thenAccept(name -> {
                        if (name instanceof String s) NAMES.put(uuid, s);
                    });
                    if (future.getNow(null) instanceof String s) {
                        NAMES.put(uuid, s);
                        return s;
                    }
                }
            } catch (Throwable t) {
                LOGGER.debug("Failed to look up name for {}", uuid, t);
            }
        }
        return null;
    }

    private static String spsAddress(UUID host) {
        try {
            Object address = Class.forName("gg.essential.sps.SpsAddress").getConstructor(UUID.class).newInstance(host);
            return address.toString();
        } catch (Throwable t) {
            LOGGER.debug("Failed to build Essential world address", t);
            return null;
        }
    }

    // ---- Reflection helpers ----

    private static Object essential() {
        return invokeStatic("gg.essential.Essential", "getInstance");
    }

    private static Object connectionManager() {
        return call(essential(), "getConnectionManager");
    }

    private static Object spsManager() {
        return call(connectionManager(), "getSpsManager");
    }

    private static Object invokeStatic(String className, String methodName) {
        Method m = method(className, methodName);
        if (m == null) return null;
        try {
            return m.invoke(null);
        } catch (Throwable t) {
            LOGGER.debug("Essential call {}.{} failed", className, methodName, t);
            return null;
        }
    }

    /** Calls a public no-arg method on an Essential object; null when the target or method is missing. */
    private static Object call(Object target, String methodName) {
        if (target == null) return null;
        String key = target.getClass().getName() + "#" + methodName;
        if (FAILED.contains(key)) return null;
        try {
            Method m = METHODS.computeIfAbsent(key, k -> {
                try {
                    // Essential's state objects are often non-public Kotlin classes
                    Method found = target.getClass().getMethod(methodName);
                    found.setAccessible(true);
                    return found;
                } catch (NoSuchMethodException e) {
                    throw new RuntimeException(e);
                }
            });
            return m.invoke(target);
        } catch (Throwable t) {
            if (FAILED.add(key)) LOGGER.warn("Essential method {} is unavailable", key, t);
            return null;
        }
    }

    private static Method method(String className, String methodName, Class<?>... params) {
        String key = className + "#" + methodName;
        if (FAILED.contains(key)) return null;
        try {
            return METHODS.computeIfAbsent(key, k -> {
                try {
                    return Class.forName(className).getMethod(methodName, params);
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (Throwable t) {
            if (FAILED.add(key)) LOGGER.warn("Essential method {} is unavailable", key, t);
            return null;
        }
    }
}
