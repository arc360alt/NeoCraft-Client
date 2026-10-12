package net.alan.gui;

import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Client config stored in {@code config/sirius_ui.properties}.
 */
public class Config {
    private static final Logger LOGGER = LoggerFactory.getLogger(Config.class);
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(Main.MOD_ID + ".properties");

    public static final BooleanValue ENABLE_CUSTOM_UI = new BooleanValue("enableCustomUi", true,
            "Enable SIRIUS Ui's Json Ui Engine. Set to false to use vanilla screens.");

    private static final BooleanValue[] VALUES = {ENABLE_CUSTOM_UI};

    public static void load() {
        Properties props = new Properties();
        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH)) {
                props.load(reader);
            } catch (IOException e) {
                LOGGER.warn("Failed to read {}", PATH, e);
            }
        }
        for (BooleanValue value : VALUES) {
            String raw = props.getProperty(value.key);
            if (raw != null) {
                value.value = Boolean.parseBoolean(raw.trim());
            }
        }
        save();
    }

    public static void save() {
        StringBuilder comments = new StringBuilder("SIRIUS Ui client config");
        Properties props = new Properties();
        for (BooleanValue value : VALUES) {
            comments.append("\n").append(value.key).append(": ").append(value.comment);
            props.setProperty(value.key, Boolean.toString(value.value));
        }
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH)) {
                props.store(writer, comments.toString());
            }
        } catch (IOException e) {
            LOGGER.warn("Failed to write {}", PATH, e);
        }
    }

    public static final class BooleanValue {
        private final String key;
        private final String comment;
        private boolean value;

        private BooleanValue(String key, boolean defaultValue, String comment) {
            this.key = key;
            this.value = defaultValue;
            this.comment = comment;
        }

        public boolean get() {
            return value;
        }

        public void set(boolean value) {
            this.value = value;
        }
    }
}
