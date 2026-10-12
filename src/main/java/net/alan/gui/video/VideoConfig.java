package net.alan.gui.video;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Video settings and presets spanning vanilla options (options.txt), Sodium (sodium-options.json) and
 * Sodium Extra (sodium-extra-options.json). Sodium and Sodium Extra are optional dependencies, so their
 * live config objects are reached by reflection; changing them live and letting them save keeps the
 * running game and the files in sync.
 */
public final class VideoConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("NeoCraft Video");
    private static final Map<String, Knob<?>> KNOBS = new LinkedHashMap<>();
    private static final List<Preset> PRESETS = new ArrayList<>();
    private static boolean initialized;

    private VideoConfig() {}

    /** The video section needs both Sodium and Sodium Extra. */
    public static boolean available() {
        FabricLoader loader = FabricLoader.getInstance();
        return loader.isModLoaded("sodium") && loader.isModLoaded("sodium-extra");
    }

    // ---- knobs ----

    public enum Kind { BOOL, NUMBER, CHOICE }

    /** One adjustable video setting, read from and written to wherever it actually lives. */
    public static final class Knob<T> {
        public final String id;
        public final Kind kind;
        public final double min, max, step;
        public final List<String> choices;
        private final Supplier<T> getter;
        private final Consumer<T> setter;

        private Knob(String id, Kind kind, double min, double max, double step, List<String> choices,
                     Supplier<T> getter, Consumer<T> setter) {
            this.id = id;
            this.kind = kind;
            this.min = min;
            this.max = max;
            this.step = step;
            this.choices = choices;
            this.getter = getter;
            this.setter = setter;
        }

        public T get() {
            try { return getter.get(); } catch (Exception e) { return null; }
        }

        public void set(T value) {
            try {
                setter.accept(value);
                dirty = true;
            } catch (Exception e) {
                LOGGER.warn("Could not set video option {}", id, e);
            }
        }

        @SuppressWarnings("unchecked")
        void setRaw(Object value) {
            if (kind == Kind.NUMBER) value = clamp(((Number) value).doubleValue());
            set((T) value);
        }

        private double clamp(double v) { return Math.max(min, Math.min(max, v)); }

        public String nameKey() { return "sirius_ui.video." + id; }
    }

    static boolean dirty;

    private static void bool(String id, Supplier<Boolean> get, Consumer<Boolean> set) {
        KNOBS.put(id, new Knob<>(id, Kind.BOOL, 0, 0, 0, List.of(), get, set));
    }

    private static void number(String id, double min, double max, double step, Supplier<Double> get, Consumer<Double> set) {
        KNOBS.put(id, new Knob<>(id, Kind.NUMBER, min, max, step, List.of(), get, set));
    }

    private static void choice(String id, List<String> choices, Supplier<String> get, Consumer<String> set) {
        KNOBS.put(id, new Knob<>(id, Kind.CHOICE, 0, 0, 0, choices, get, set));
    }

    private static Options options() { return Minecraft.getInstance().options; }

    /** Vanilla uses 32 chunks as the limit only with at least ~1 GB of heap, otherwise 16. */
    private static int maxDistance() {
        return Runtime.getRuntime().maxMemory() >= 1_000_000_000L ? 32 : 16;
    }

    private static <T> void setOption(OptionInstance<T> option, T value) {
        if (!value.equals(option.get())) option.set(value);
    }

    private static void init() {
        if (initialized) return;
        initialized = true;

        if (graphicsApiOption() != null) {
            choice("graphics_api", List.of("vulkan", "opengl", "default"),
                    () -> ((Enum<?>) graphicsApiOption().get()).name().toLowerCase(Locale.ROOT),
                    v -> setGraphicsApi(v));
        }
        number("render_distance", 2, maxDistance(), 1,
                () -> (double) options().renderDistance().get(),
                v -> setOption(options().renderDistance(), (int) Math.round(v)));
        number("simulation_distance", 5, maxDistance(), 1,
                () -> (double) options().simulationDistance().get(),
                v -> setOption(options().simulationDistance(), (int) Math.round(v)));
        number("entity_distance", 0.5, 5.0, 0.25,
                () -> options().entityDistanceScaling().get(),
                v -> setOption(options().entityDistanceScaling(), v));
        choice("particles", List.of("all", "decreased", "minimal", "none"),
                () -> !extraBool("particleSettings", "particles") ? "none"
                        : options().particles().get().name().toLowerCase(Locale.ROOT),
                v -> {
                    boolean none = v.equals("none");
                    setExtraBool("particleSettings", "particles", !none);
                    setOption(options().particles(), none ? ParticleStatus.MINIMAL : ParticleStatus.valueOf(v.toUpperCase(Locale.ROOT)));
                });
        choice("clouds", List.of("off", "fast", "fancy"),
                () -> options().cloudStatus().get().name().toLowerCase(Locale.ROOT),
                v -> setOption(options().cloudStatus(), CloudStatus.valueOf(v.toUpperCase(Locale.ROOT))));
        number("cloud_distance", 2, 128, 2,
                () -> (double) options().cloudRange().get(),
                v -> setOption(options().cloudRange(), (int) Math.round(v)));
        bool("fancy_leaves", () -> options().cutoutLeaves().get(), v -> setOption(options().cutoutLeaves(), v));
        bool("improved_transparency", () -> options().improvedTransparency().get(), v -> setOption(options().improvedTransparency(), v));
        bool("smooth_lighting", () -> options().ambientOcclusion().get(), v -> setOption(options().ambientOcclusion(), v));
        bool("entity_shadows", () -> options().entityShadows().get(), v -> setOption(options().entityShadows(), v));
        number("biome_blend", 0, 7, 1,
                () -> (double) options().biomeBlendRadius().get(),
                v -> setOption(options().biomeBlendRadius(), (int) Math.round(v)));
        number("mipmap_levels", 0, 4, 1,
                () -> (double) options().mipmapLevels().get(),
                v -> setOption(options().mipmapLevels(), (int) Math.round(v)));
        number("weather_radius", 3, 10, 1,
                () -> (double) options().weatherRadius().get(),
                v -> setOption(options().weatherRadius(), (int) Math.round(v)));
        number("chunk_fade_in", 0, 2, 0.05,
                () -> options().chunkSectionFadeInTime().get(),
                v -> setOption(options().chunkSectionFadeInTime(), Math.round(v * 20) / 20.0));
        bool("vignette", () -> options().vignette().get(), v -> setOption(options().vignette(), v));
        number("max_fps", 10, 260, 10,
                () -> (double) options().framerateLimit().get(),
                v -> setOption(options().framerateLimit(), (int) Math.round(v)));
        bool("vsync", () -> options().enableVsync().get(), v -> setOption(options().enableVsync(), v));

        // Sodium Extra
        bool("animations", () -> extraBool("animationSettings", "animation"), v -> setExtraBool("animationSettings", "animation", v));
        bool("sky", () -> extraBool("detailSettings", "sky"), v -> setExtraBool("detailSettings", "sky", v));
        bool("sun_moon", () -> extraBool("detailSettings", "sun") && extraBool("detailSettings", "moon"), v -> {
            setExtraBool("detailSettings", "sun", v);
            setExtraBool("detailSettings", "moon", v);
        });
        bool("stars", () -> extraBool("detailSettings", "stars"), v -> setExtraBool("detailSettings", "stars", v));
        bool("rain_snow", () -> extraBool("detailSettings", "rainSnow"), v -> setExtraBool("detailSettings", "rainSnow", v));
        bool("beacon_beams", () -> extraBool("renderSettings", "beaconBeam"), v -> setExtraBool("renderSettings", "beaconBeam", v));
        bool("enchanting_book", () -> extraBool("renderSettings", "enchantingTableBook"), v -> setExtraBool("renderSettings", "enchantingTableBook", v));
        bool("decorations", () -> extraBool("renderSettings", "itemFrame") && extraBool("renderSettings", "armorStand")
                && extraBool("renderSettings", "painting"), v -> {
            setExtraBool("renderSettings", "itemFrame", v);
            setExtraBool("renderSettings", "armorStand", v);
            setExtraBool("renderSettings", "painting", v);
        });

        // Sodium
        bool("entity_culling", () -> sodiumBool("performance", "useEntityCulling"), v -> setSodiumBool("performance", "useEntityCulling", v));
        bool("fog_occlusion", () -> sodiumBool("performance", "useFogOcclusion"), v -> setSodiumBool("performance", "useFogOcclusion", v));
        bool("visible_animations_only", () -> sodiumBool("performance", "animateOnlyVisibleTextures"),
                v -> setSodiumBool("performance", "animateOnlyVisibleTextures", v));

        definePresets();
    }

    public static List<Knob<?>> knobs() {
        init();
        return new ArrayList<>(KNOBS.values());
    }

    // ---- presets ----

    public record Preset(String id, Map<String, Object> values) {
        public String nameKey() { return "sirius_ui.video.preset." + id; }
        public String descriptionKey() { return nameKey() + ".desc"; }
    }

    private static final class PresetBuilder {
        private final Map<String, Object> values = new LinkedHashMap<>();

        PresetBuilder with(String knob, Object value) {
            values.put(knob, value instanceof Integer i ? (double) i : value);
            return this;
        }

        /** Everything Sodium Extra can switch off for looks, on or off together. */
        PresetBuilder extras(boolean on) {
            for (String k : List.of("animations", "sky", "sun_moon", "stars", "rain_snow", "beacon_beams", "enchanting_book", "decorations")) {
                with(k, on);
            }
            return this;
        }

        PresetBuilder sodiumCulling() {
            return with("entity_culling", true).with("fog_occlusion", true).with("visible_animations_only", true);
        }
    }

    private static void preset(String id, PresetBuilder b) {
        PRESETS.add(new Preset(id, b.values));
    }

    private static PresetBuilder base() {
        PresetBuilder b = new PresetBuilder().sodiumCulling();
        // Vulkan where the game offers it
        if (KNOBS.containsKey("graphics_api")) b.with("graphics_api", "vulkan");
        return b;
    }

    private static void definePresets() {
        preset("bare_minimum", base()
                .with("render_distance", 8).with("simulation_distance", 5).with("entity_distance", 0.5)
                .with("particles", "none").with("clouds", "off").with("cloud_distance", 2)
                .with("fancy_leaves", false).with("improved_transparency", false).with("smooth_lighting", false)
                .with("entity_shadows", false).with("biome_blend", 0).with("mipmap_levels", 0)
                .with("weather_radius", 3).with("chunk_fade_in", 0.0).with("vignette", false)
                .extras(false));
        preset("low", base()
                .with("render_distance", 8).with("simulation_distance", 6).with("entity_distance", 0.75)
                .with("particles", "minimal").with("clouds", "off").with("cloud_distance", 32)
                .with("fancy_leaves", false).with("improved_transparency", false).with("smooth_lighting", true)
                .with("entity_shadows", false).with("biome_blend", 0).with("mipmap_levels", 2)
                .with("weather_radius", 5).with("chunk_fade_in", 0.0).with("vignette", false)
                .extras(true).with("animations", false).with("stars", false));
        preset("balanced", base()
                .with("render_distance", 12).with("simulation_distance", 8).with("entity_distance", 1.0)
                .with("particles", "decreased").with("clouds", "fast").with("cloud_distance", 64)
                .with("fancy_leaves", true).with("improved_transparency", false).with("smooth_lighting", true)
                .with("entity_shadows", true).with("biome_blend", 2).with("mipmap_levels", 4)
                .with("weather_radius", 8).with("chunk_fade_in", 0.5).with("vignette", true)
                .extras(true));
        preset("high", base()
                .with("render_distance", 16).with("simulation_distance", 10).with("entity_distance", 1.5)
                .with("particles", "all").with("clouds", "fancy").with("cloud_distance", 128)
                .with("fancy_leaves", true).with("improved_transparency", false).with("smooth_lighting", true)
                .with("entity_shadows", true).with("biome_blend", 3).with("mipmap_levels", 4)
                .with("weather_radius", 10).with("chunk_fade_in", 0.75).with("vignette", true)
                .extras(true));
        preset("ultra", base()
                .with("render_distance", 32).with("simulation_distance", 12).with("entity_distance", 2.5)
                .with("particles", "all").with("clouds", "fancy").with("cloud_distance", 128)
                .with("fancy_leaves", true).with("improved_transparency", true).with("smooth_lighting", true)
                .with("entity_shadows", true).with("biome_blend", 5).with("mipmap_levels", 4)
                .with("weather_radius", 10).with("chunk_fade_in", 0.75).with("vignette", true)
                .extras(true));
        preset("pvp", base()
                .with("render_distance", 8).with("simulation_distance", 6).with("entity_distance", 1.5)
                .with("particles", "decreased").with("clouds", "off").with("cloud_distance", 2)
                .with("fancy_leaves", false).with("improved_transparency", false).with("smooth_lighting", true)
                .with("entity_shadows", false).with("biome_blend", 1).with("mipmap_levels", 2)
                .with("weather_radius", 3).with("chunk_fade_in", 0.0).with("vignette", false)
                .extras(true).with("rain_snow", false).with("stars", false));
        // Minecraft's own defaults, with every Sodium Extra detail on
        PresetBuilder vanilla = new PresetBuilder().sodiumCulling()
                .with("render_distance", 12).with("simulation_distance", 12).with("entity_distance", 1.0)
                .with("particles", "all").with("clouds", "fancy").with("cloud_distance", 128)
                .with("fancy_leaves", true).with("improved_transparency", false).with("smooth_lighting", true)
                .with("entity_shadows", true).with("biome_blend", 2).with("mipmap_levels", 4)
                .with("weather_radius", 10).with("chunk_fade_in", 0.75).with("vignette", true)
                .extras(true);
        if (KNOBS.containsKey("graphics_api")) vanilla.with("graphics_api", "default");
        preset("default", vanilla);
    }

    public static List<Preset> presets() {
        init();
        return PRESETS;
    }

    public static Preset defaultPreset() {
        return presets().get(presets().size() - 1);
    }

    public static void apply(Preset preset) {
        init();
        for (Map.Entry<String, Object> e : preset.values().entrySet()) {
            Knob<?> knob = KNOBS.get(e.getKey());
            if (knob != null) knob.setRaw(e.getValue());
        }
        save();
    }

    /** True when every value of the preset is what the game currently uses. */
    public static boolean matches(Preset preset) {
        init();
        for (Map.Entry<String, Object> e : preset.values().entrySet()) {
            Knob<?> knob = KNOBS.get(e.getKey());
            if (knob == null) continue;
            Object current = knob.get();
            Object wanted = e.getValue();
            if (knob.kind == Kind.NUMBER) {
                double w = knob.clamp(((Number) wanted).doubleValue());
                if (current == null || Math.abs(((Number) current).doubleValue() - w) > 1e-6) return false;
            } else if (!wanted.equals(current)) {
                return false;
            }
        }
        return true;
    }

    /** Writes options.txt, sodium-options.json and sodium-extra-options.json if anything changed. */
    public static void save() {
        if (!dirty) return;
        dirty = false;
        Minecraft mc = Minecraft.getInstance();
        // Individual tweaks no longer match one of vanilla's graphics presets
        if (options().graphicsPreset().get() != GraphicsPreset.CUSTOM) {
            options().graphicsPreset().set(GraphicsPreset.CUSTOM);
        }
        options().save();
        try {
            Object sodium = sodiumOptions();
            sodium.getClass().getMethod("writeToDisk", sodium.getClass()).invoke(null, sodium);
        } catch (Exception e) {
            LOGGER.warn("Could not save Sodium options", e);
        }
        try {
            Object extra = extraOptions();
            extra.getClass().getMethod("writeChanges").invoke(extra);
        } catch (Exception e) {
            LOGGER.warn("Could not save Sodium Extra options", e);
        }
        // Sodium Extra's sky/detail switches and Sodium's culling are read when chunks are built
        if (mc.level != null) net.alan.gui.util.McCompat.reloadChunks();
    }

    // ---- graphics API (only in Minecraft 26.2+) ----

    @SuppressWarnings("unchecked")
    private static OptionInstance<Object> graphicsApiOption() {
        try {
            return (OptionInstance<Object>) Options.class.getMethod("preferredGraphicsBackend").invoke(options());
        } catch (Exception e) {
            return null;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setGraphicsApi(String value) {
        OptionInstance<Object> option = graphicsApiOption();
        if (option == null) return;
        Class<? extends Enum> type = ((Enum) option.get()).getDeclaringClass();
        Object wanted = Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        if (!wanted.equals(option.get())) {
            option.set(wanted);
            restartNeeded = true;
        }
    }

    private static boolean restartNeeded;

    /** Switching the graphics API only takes effect after restarting the game. */
    public static boolean restartNeeded() { return restartNeeded; }

    // ---- Sodium / Sodium Extra reflection ----

    private static Object sodiumOptions() throws Exception {
        return Class.forName("net.caffeinemc.mods.sodium.client.SodiumClientMod").getMethod("options").invoke(null);
    }

    private static Object extraOptions() throws Exception {
        return Class.forName("me.flashyreese.mods.sodiumextra.client.SodiumExtraClientMod").getMethod("options").invoke(null);
    }

    private static Field field(Object owner, String name) throws Exception {
        Field f = owner.getClass().getField(name);
        f.setAccessible(true);
        return f;
    }

    private static boolean readBool(Object root, String group, String name) {
        try {
            Object g = field(root, group).get(root);
            return field(g, name).getBoolean(g);
        } catch (Exception e) {
            return true;
        }
    }

    private static void writeBool(Object root, String group, String name, boolean value) {
        try {
            Object g = field(root, group).get(root);
            field(g, name).setBoolean(g, value);
        } catch (Exception e) {
            LOGGER.warn("Could not set {}.{}", group, name, e);
        }
    }

    private static boolean extraBool(String group, String name) {
        try { return readBool(extraOptions(), group, name); } catch (Exception e) { return true; }
    }

    private static void setExtraBool(String group, String name, boolean value) {
        try { writeBool(extraOptions(), group, name, value); } catch (Exception e) { LOGGER.warn("Sodium Extra unavailable", e); }
    }

    private static boolean sodiumBool(String group, String name) {
        try { return readBool(sodiumOptions(), group, name); } catch (Exception e) { return true; }
    }

    private static void setSodiumBool(String group, String name, boolean value) {
        try { writeBool(sodiumOptions(), group, name, value); } catch (Exception e) { LOGGER.warn("Sodium unavailable", e); }
    }
}
