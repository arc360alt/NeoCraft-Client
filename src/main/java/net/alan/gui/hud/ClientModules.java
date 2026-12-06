package net.alan.gui.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.alan.gui.Config;
import net.alan.gui.hud.module.*;
import net.alan.gui.hud.screen.HudEditorScreen;
import net.alan.gui.util.McCompat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Registry, persistence and HUD drawing for all client modules. */
public final class ClientModules {
    private static final Logger LOGGER = LoggerFactory.getLogger(ClientModules.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sirius_ui").resolve("client_modules.json");
    private static final Map<String, HudModule> MODULES = new LinkedHashMap<>();
    // Last loaded config, so elements from mods that register late (or aren't installed right now) keep their data
    private static JsonObject savedRoot = new JsonObject();
    private static boolean initialized;

    private ClientModules() {}

    /** Every module the client offers. Add new modules here. */
    private static void registerAll() {
        // Readouts
        register(new FpsModule());
        register(new CpsModule());
        register(new PingModule());
        register(new CoordinatesModule());
        register(new SpeedModule());
        register(new TpsModule());
        register(new SystemUsageModule());
        register(new RealTimeModule());
        register(new GameTimeModule());
        register(new DayCounterModule());
        register(new BiomeModule());
        register(new LightLevelModule());
        register(new ServerIpModule());
        register(new PlayerCountModule());
        register(new EntityCountModule());
        register(new SessionTimeModule());
        register(new CombatModule());
        register(new SessionStatsModule());
        register(new NearbyPlayersModule());
        // Widgets
        register(new KeystrokesModule());
        register(new ArmorModule());
        register(new PotionsModule());
        register(new ArrowModule());
        register(new ItemPickupModule());
        register(new CompassModule());
        register(new PackDisplayModule());
        register(new PlayerModelModule());
        register(new IconModule());
        register(new ToggleModifiersModule());
        register(new CrosshairModule());
        register(new BlockInfoModule());
        register(new CooldownsModule());
        register(new MinimapModule());
        register(new SaturationModule());
        register(new DurabilityWarningModule());
        register(new FrameGraphModule());
        // Only exists with Serene Seasons installed; the module and its compat class aren't loaded otherwise
        if (net.alan.gui.compat.SereneSeasonsCompat.isLoaded()) register(new SeasonsModule());
        // Vanilla HUD elements that can be moved
        register(new VanillaElements.Hotbar());
        register(new VanillaElements.Scoreboard());
        register(new VanillaElements.ActionBar());
        register(new VanillaElements.BossBar());
        // Features
        register(new ZoomModule());
        register(new FullbrightModule());
        register(new TimeChangerModule());
        register(new BlockOutlineModule());
        register(new net.alan.gui.theme.ThemeModule());
        register(new MenuAnimationsModule());
        register(new ItemPhysicsModule());
        register(new CombatVisualsModule());
        register(new WaypointsModule());
        register(new ChatModule());
        register(new InventorySearchModule());
        register(new AllItemsModule());
        register(new FavoriteWorldsModule());
        register(new WorldMapModule());
        register(new VisualTweaksModule());
        register(new EntityCullingModule());
        // Singleplayer-only gameplay helpers
        register(new VeinMinerModule());
        register(new TreeHarvesterModule());
    }

    private static void register(HudModule module) {
        MODULES.put(module.id(), module);
    }

    /**
     * Adds a module from another mod (see {@link net.alan.gui.api.NeoCraftHudApi}). Modules registered
     * after start-up get their saved position and settings straight away.
     */
    public static void registerExternal(HudModule module) {
        if (MODULES.containsKey(module.id())) {
            LOGGER.warn("HUD element {} is already registered, ignoring the second registration", module.id());
            return;
        }
        register(module);
        if (initialized && savedRoot.has(module.id())) {
            try {
                module.load(savedRoot.getAsJsonObject(module.id()));
            } catch (Exception e) {
                LOGGER.warn("Failed to load saved data for {}", module.id(), e);
            }
        }
    }

    public static void init() {
        registerAll();
        // Other mods add their elements through the "neocraft_ui:hud" entrypoint
        for (var container : FabricLoader.getInstance().getEntrypointContainers(
                net.alan.gui.api.NeoCraftHudEntrypoint.KEY, net.alan.gui.api.NeoCraftHudEntrypoint.class)) {
            try {
                container.getEntrypoint().registerHudElements();
            } catch (Throwable t) {
                LOGGER.error("Mod {} failed to register its HUD elements", container.getProvider().getMetadata().getId(), t);
            }
        }
        load();
        initialized = true;
    }

    public static List<HudModule> all() {
        return Collections.unmodifiableList(new ArrayList<>(MODULES.values()));
    }

    @SuppressWarnings("unchecked")
    public static <T extends HudModule> T get(String id) {
        return (T) MODULES.get(id);
    }

    /** True when the module exists and is on, and the client features are enabled at all. */
    public static boolean active(String id) {
        HudModule module = MODULES.get(id);
        return module != null && module.isEnabled() && module.unavailableReason() == null && Config.ENABLE_CUSTOM_UI.get();
    }

    public static void tick() {
        if (!Config.ENABLE_CUSTOM_UI.get()) return;
        for (HudModule module : MODULES.values()) {
            if (module.isEnabled()) module.tick();
        }
    }

    /** Draws the enabled HUD modules (called after the vanilla HUD). */
    public static void render(GuiGraphicsExtractor graphics, float delta) {
        if (!Config.ENABLE_CUSTOM_UI.get()) return;
        // The HUD editor draws the modules itself so they can be dragged
        if (McCompat.getScreen() instanceof HudEditorScreen) return;
        // F1 hides the HUD: ours too, overlays (waypoint markers, durability glow, zoom level) included
        if (McCompat.hudHidden()) return;
        for (HudModule module : MODULES.values()) {
            if (!module.isEnabled()) continue;
            if (inWorld()) module.renderOverlay(graphics, delta);
            if (!module.hasHud() || module instanceof VanillaElementModule) continue;
            drawModule(graphics, module, delta, false);
        }
    }

    public static void drawModule(GuiGraphicsExtractor graphics, HudModule module, float delta, boolean preview) {
        int[] b = module.bounds(graphics.guiWidth(), graphics.guiHeight());
        graphics.pose().pushMatrix();
        graphics.pose().translate(b[0], b[1]);
        graphics.pose().scale(module.scale(), module.scale());
        module.render(graphics, delta, preview);
        module.markRendered();
        graphics.pose().popMatrix();
    }

    public static void load() {
        if (!Files.exists(FILE)) return;
        try (Reader reader = Files.newBufferedReader(FILE)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            savedRoot = root;
            for (HudModule module : MODULES.values()) {
                if (root.has(module.id())) {
                    module.load(root.getAsJsonObject(module.id()));
                }
            }
            // The Memory module became System Usage; carry over its on/off state, position and look
            if (!root.has("system_usage") && root.has("memory")) {
                get("system_usage").load(root.getAsJsonObject("memory"));
            }
        } catch (Exception e) {
            LOGGER.error("Failed to load {}", FILE, e);
        }
    }

    public static void save() {
        // Start from the loaded file so entries of mods that aren't installed this session survive
        JsonObject root = savedRoot.deepCopy();
        for (HudModule module : MODULES.values()) root.add(module.id(), module.save());
        savedRoot = root;
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(root, writer);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to save {}", FILE, e);
        }
    }

    public static boolean inWorld() {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().player != null;
    }
}
