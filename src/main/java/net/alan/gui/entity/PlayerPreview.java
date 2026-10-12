package net.alan.gui.entity;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.function.Supplier;

/**
 * Animated preview of the local player's skin for screens shown outside a world (e.g. the title
 * screen). GUI entity rendering only needs a render state, so no fake level or entity is required.
 */
public class PlayerPreview {
    // Vanilla swing duration without haste/mining fatigue
    private static final int SWING_DURATION = 6;

    private Supplier<PlayerSkin> skinLookup;

    private String currentState = "idle";
    private float walkSpeed = 0.5F;
    private float walkAmplitude = 0.4F;
    private boolean attackEnabled = true;

    private float walkPosition;
    private float walkSpeedCurrent;
    private float ageInTicks;

    private boolean swinging;
    private int swingTime;
    private float swingAccumulator;

    public void setAnimationConfig(String state, float walkSpeed, float walkAmplitude, boolean attackEnabled) {
        this.currentState = state;
        this.walkSpeed = walkSpeed;
        this.walkAmplitude = walkAmplitude;
        this.attackEnabled = attackEnabled;
    }

    public void triggerSwing() {
        if (!attackEnabled) return;
        if (!this.swinging || this.swingTime >= SWING_DURATION / 2 || this.swingTime < 0) {
            this.swingTime = -1;
            this.swinging = true;
        }
    }

    public void updateAnimation() {
        float deltaTime = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaTicks();
        this.ageInTicks += deltaTime;

        if ("walk".equals(currentState)) {
            // Same integration as WalkAnimationState#update
            float target = walkSpeed * deltaTime;
            this.walkSpeedCurrent += (target - this.walkSpeedCurrent) * walkAmplitude;
            this.walkPosition += this.walkSpeedCurrent;
        }

        if (this.swinging) {
            swingAccumulator += deltaTime;
            while (swingAccumulator >= 1.0F) {
                swingAccumulator -= 1.0F;
                this.swingTime++;
            }
            if (this.swingTime >= SWING_DURATION) {
                this.swingTime = 0;
                this.swinging = false;
                swingAccumulator = 0;
            }
        }
    }

    public AvatarRenderState createRenderState() {
        AvatarRenderState state = new AvatarRenderState();
        state.skin = getSkin();
        state.showHat = true;
        state.showJacket = true;
        state.showLeftPants = true;
        state.showRightPants = true;
        state.showLeftSleeve = true;
        state.showRightSleeve = true;
        state.showCape = true;
        state.ageInTicks = this.ageInTicks;
        state.walkAnimationPos = this.walkPosition;
        state.walkAnimationSpeed = Math.min(this.walkSpeedCurrent, 1.0F);
        float swingProgress = Math.max(0, this.swingTime) / (float) SWING_DURATION;
        //? if >=26.3 {
        /*if (this.swinging) {
            state.currentSwing = new net.minecraft.world.entity.LivingEntity.SwingDescription(
                    net.minecraft.world.InteractionHand.MAIN_HAND,
                    net.minecraft.world.item.component.SwingAnimation.DEFAULT, SWING_DURATION);
        }
        state.swingAnimation = swingProgress;
        *///?} else {
        state.attackTime = swingProgress;
        //?}
        state.boundingBoxWidth = 0.6F;
        state.boundingBoxHeight = 1.8F;
        state.eyeHeight = 1.62F;
        state.lightCoords = 0xF000F0;
        return state;
    }

    private PlayerSkin getSkin() {
        if (skinLookup == null) {
            Minecraft mc = Minecraft.getInstance();
            GameProfile profile = mc.getGameProfile();
            skinLookup = mc.getSkinManager().createLookup(profile, false);
        }
        return skinLookup.get();
    }
}
