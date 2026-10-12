package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A small live model of your player, like the "Player" HUD in other clients. */
public class PlayerModelModule extends HudModule {
    private final NumberSetting rotation = add(new NumberSetting("rotation", "sirius_ui.setting.rotation", 25, -180, 180, 5));

    public PlayerModelModule() {
        super("player", Category.HUD, false, 0.02F, 0.75F);
        width = 40;
        height = 70;
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        width = 40;
        height = 70;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) {
            if (preview) g.fill(0, 0, width, height, 0x40FFFFFF);
            return;
        }
        EntityRenderState state = mc.getEntityRenderDispatcher().getRenderer(p).createRenderState(p, delta);
        float entityScale = 1.0F;
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F + rotation.getFloat();
            living.yRot = 0;
            living.xRot = 0;
            entityScale = living.scale;
        }
        state.nameTag = null;
        state.lightCoords = 0xF000F0;
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Vector3f translate = new Vector3f(0.0F, state.boundingBoxHeight / 2.0F, 0.0F);
        g.entity(state, 30.0F / entityScale, translate, pose, new Quaternionf(), 0, 0, width, height);
    }
}
