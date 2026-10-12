package net.alan.gui.render;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.alan.gui.Config;
import net.alan.gui.Main;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Draws the client logo in the bottom-left corner of in-game screens, configured by
 * {@code assets/sirius_ui/corner_logo.json}.
 */
public final class CornerLogo {
    private static final Logger LOGGER = LoggerFactory.getLogger(CornerLogo.class);
    private static final Identifier CONFIG = Identifier.fromNamespaceAndPath(Main.MOD_ID, "corner_logo.json");
    private static final Identifier SCALED_TEXTURE = Identifier.fromNamespaceAndPath(Main.MOD_ID, "dynamic/corner_logo");

    private static Settings settings;
    private static ScaledImage image;

    private record Settings(boolean enabled, boolean onlyInWorld, Identifier texture, int height, int margin,
                            float opacity, Set<String> excludedScreens) {}

    private CornerLogo() {}

    /** Called after resource reloads so a replaced image or config is picked up. */
    public static void invalidate() {
        settings = null;
        image = null;
    }

    public static void render(GuiGraphicsExtractor graphics, Screen screen) {
        if (!Config.ENABLE_CUSTOM_UI.get()) return;
        Settings s = settings();
        if (!s.enabled() || s.excludedScreens().contains(screen.getClass().getSimpleName())) return;
        if (s.onlyInWorld() && Minecraft.getInstance().level == null) return;
        if (image == null) image = new ScaledImage(s.texture(), SCALED_TEXTURE);
        int y = graphics.guiHeight() - s.margin() - s.height();
        image.draw(graphics, s.margin(), y, s.height(), s.opacity(), 1.0F);
    }
    private static Settings settings() {
        if (settings != null) return settings;
        boolean enabled = true;
        boolean onlyInWorld = true;
        Identifier texture = Identifier.fromNamespaceAndPath(Main.MOD_ID, "textures/gui/images/title/cornertitle.png");
        int height = 12;
        int margin = 4;
        float opacity = 1.0F;
        Set<String> excluded = new HashSet<>();
        Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(CONFIG);
        if (resource.isPresent()) {
            try (Reader reader = resource.get().openAsReader()) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.has("enabled")) enabled = json.get("enabled").getAsBoolean();
                if (json.has("only_in_world")) onlyInWorld = json.get("only_in_world").getAsBoolean();
                if (json.has("texture")) texture = Identifier.parse(json.get("texture").getAsString());
                if (json.has("height")) height = json.get("height").getAsInt();
                if (json.has("margin")) margin = json.get("margin").getAsInt();
                if (json.has("opacity")) opacity = json.get("opacity").getAsFloat();
                if (json.has("excluded_screens")) {
                    for (JsonElement e : json.getAsJsonArray("excluded_screens")) excluded.add(e.getAsString());
                }
            } catch (Exception e) {
                LOGGER.error("Failed to read {}", CONFIG, e);
            }
        }
        settings = new Settings(enabled, onlyInWorld, texture, Math.max(1, height), Math.max(0, margin), opacity, excluded);
        return settings;
    }

}
