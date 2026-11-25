package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;

/** Performance: stop drawing entities beyond a set distance (players and bosses can be kept). */
public class EntityCullingModule extends HudModule {
    private final NumberSetting distance = add(new NumberSetting("distance", "sirius_ui.setting.entity_render_distance", 48, 8, 256, 8));
    private final BooleanSetting keepPlayers = add(new BooleanSetting("keep_players", "sirius_ui.setting.entity_keep_players", true));
    private final BooleanSetting keepGlowing = add(new BooleanSetting("keep_glowing", "sirius_ui.setting.entity_keep_glowing", true));

    public EntityCullingModule() {
        super("entity_culling", Category.VISUAL, false);
    }

    @Override public boolean hasHud() { return false; }

    /** True when the entity is far enough away to skip. */
    public boolean cull(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        Entity camera = mc.getCameraEntity();
        if (camera == null || entity == camera || entity == mc.player) return false;
        if (keepPlayers.get() && entity instanceof Player) return false;
        if (entity instanceof EnderDragon || entity instanceof WitherBoss) return false;
        if (keepGlowing.get() && entity.isCurrentlyGlowing()) return false;
        double d = distance.get();
        return entity.distanceToSqr(camera) > d * d;
    }
}
