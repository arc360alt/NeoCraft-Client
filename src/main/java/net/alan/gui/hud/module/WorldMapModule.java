package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.map.WorldMapCache;
import net.alan.gui.hud.setting.BooleanSetting;
import net.minecraft.client.KeyMapping;

/**
 * Fullscreen world map (M): drag to pan, scroll to zoom, click to add a waypoint. The map is drawn
 * by {@link net.alan.gui.hud.map.WorldMapScreen} from terrain {@link WorldMapCache} remembers.
 */
public class WorldMapModule extends HudModule {
    public static KeyMapping key;

    /** Keep recording terrain while playing, so the map also shows places passed through earlier. */
    public final BooleanSetting background = add(new BooleanSetting("background", "sirius_ui.setting.world_map_background", true));

    public WorldMapModule() {
        super("world_map", Category.UTILITY, true);
    }

    @Override public boolean hasHud() { return false; }

    @Override
    public void tick() {
        if (background.get()) WorldMapCache.scan(6);
    }

    @Override
    protected void onDisable() {
        WorldMapCache.clear();
    }
}
