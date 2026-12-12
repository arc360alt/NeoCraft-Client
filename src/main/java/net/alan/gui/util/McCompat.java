package net.alan.gui.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

import java.nio.file.Path;

/**
 * Minecraft APIs that differ between the supported 26.x versions. Branches are switched by
 * Stonecutter, so every other class can call these without version checks.
 */
public final class McCompat {
    private McCompat() {}

    public static void setScreen(Screen screen) {
        //? if >=26.2 {
        /*Minecraft.getInstance().gui.setScreen(screen);
        *///?} else {
        Minecraft.getInstance().setScreen(screen);
        //?}
    }

    public static Screen getScreen() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gui.screen();
        *///?} else {
        return Minecraft.getInstance().screen;
        //?}
    }

    /** Whether the HUD is hidden with F1 (the flag moved from Options to the HUD itself in 26.2). */
    public static boolean hudHidden() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gui.hud.isHidden();
        *///?} else {
        return Minecraft.getInstance().options.hideGui;
        //?}
    }

    /** A UI sound (26.4 takes only holders and always wants pitch and volume). */
    public static SimpleSoundInstance uiSound(Holder<SoundEvent> sound, float pitch, float volume) {
        //? if >=26.4 {
        /*return SimpleSoundInstance.forUI(sound, pitch, volume);
        *///?} else {
        return SimpleSoundInstance.forUI(sound.value(), pitch, volume);
        //?}
    }

    /** A UI sound at vanilla's default UI volume (0.25). */
    public static SimpleSoundInstance uiSound(Holder<SoundEvent> sound, float pitch) {
        return uiSound(sound, pitch, 0.25F);
    }

    public static SimpleSoundInstance uiSound(SoundEvent sound, float pitch) {
        return uiSound(Holder.direct(sound), pitch, 0.25F);
    }

    public static ToastManager toastManager() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gui.toastManager();
        *///?} else {
        return Minecraft.getInstance().getToastManager();
        //?}
    }

    /** True in a singleplayer world that has not been opened to LAN/friends. */
    public static boolean isSingleplayer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getSingleplayerServer() != null && !mc.getSingleplayerServer().isPublished();
    }

    /** The GUI render state of the current frame (the getter was renamed in 26.2). */
    public static net.minecraft.client.renderer.state.gui.GuiRenderState guiRenderState() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gameRenderer.gameRenderState().guiRenderState;
        *///?} else {
        return Minecraft.getInstance().gameRenderer.getGameRenderState().guiRenderState;
        //?}
    }

    public static void extractPanorama(GuiGraphicsExtractor graphics, int width, int height) {
        //? if >=26.2 {
        /*Minecraft.getInstance().gameRenderer.panorama().extractRenderState(graphics, width, height);
        *///?} else {
        Minecraft.getInstance().gameRenderer.getPanorama().extractRenderState(graphics, width, height, true);
        //?}
    }

    /** The second key code of a key event (GLFW scancode before 26.3, SDL keycode since). */
    public static int secondaryKeyCode(KeyEvent event) {
        //? if >=26.3 {
        /*return event.keycode();
        *///?} else {
        return event.scancode();
        //?}
    }

    /** Starts/stops OS text input, without which typed characters never reach the GUI. */
    public static void setTextInput(Object owner, boolean active) {
        var textInput = Minecraft.getInstance().textInputManager();
        //? if >=26.3 {
        /*if (active) textInput.startTextInput(owner); else textInput.stopTextInput(owner);
        *///?} else {
        if (active) textInput.startTextInput(); else textInput.stopTextInput();
        //?}
    }

    /** Rebuilds all loaded chunks, e.g. after render settings changed. */
    public static void reloadChunks() {
        //? if >=26.2 {
        /*Minecraft.getInstance().levelExtractor.allChanged();
        *///?} else {
        Minecraft.getInstance().levelRenderer.allChanged();
        //?}
    }

    public static void openFolder(Path path) {
        //? if >=26.3 {
        /*com.mojang.blaze3d.Blaze3D.openPath(path);
        *///?} else {
        net.minecraft.util.Util.getPlatform().openPath(path);
        //?}
    }

    public static Screen optionsScreen(Screen parent) {
        Minecraft mc = Minecraft.getInstance();
        //? if >=26.3 {
        /*return new OptionsScreen(parent, mc.options);
        *///?} else {
        return new OptionsScreen(parent, mc.options, mc.level != null);
        //?}
    }

    public static net.minecraft.client.Camera mainCamera() {
        //? if >=26.2 {
        /*return Minecraft.getInstance().gameRenderer.mainCamera();
        *///?} else {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
        //?}
    }

    /** The screen the pause menu uses for opening the world to other players. */
    public static Screen shareWorldScreen(Screen parent) {
        //? if >=26.3 {
        /*return new net.minecraft.client.gui.screens.WorldOptionsScreen(parent, Minecraft.getInstance().level);
        *///?} else if >=26.2 {
        /*return new net.minecraft.client.gui.screens.MultiplayerOptionsScreen(parent);
        *///?} else {
        return new net.minecraft.client.gui.screens.ShareToLanScreen(parent);
        //?}
    }
}
