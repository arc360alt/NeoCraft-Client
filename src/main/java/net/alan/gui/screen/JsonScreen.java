package net.alan.gui.screen;

import net.alan.gui.util.McCompat;
import net.alan.gui.context.ScreenVariableRegistry;
import net.alan.gui.data.screen.ScreenLayout;
import net.alan.gui.render.screen.JsonScreenRenderer;
import net.alan.gui.util.JsonLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class JsonScreen extends Screen {
    private final Screen lastScreen;
    private final Identifier layoutId;
    private JsonScreenRenderer renderer;
    // Set when replacing a vanilla screen that was given its own "on close" callback
    private final Runnable closeAction;

    public JsonScreen(Screen lastScreen, Identifier layoutId) {
        this(lastScreen, layoutId, null);
    }

    public JsonScreen(Screen lastScreen, Identifier layoutId, Runnable closeAction) {
        super(Component.empty());
        this.lastScreen = lastScreen;
        this.layoutId = layoutId;
        this.closeAction = closeAction;
    }

    public Runnable getCloseAction() {
        return closeAction;
    }

    @Override
    protected void init() {
        super.init();
        if (this.renderer != null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ScreenLayout layout = JsonLoader.loadScreenLayout(minecraft.getResourceManager(), layoutId);
        if (layout != null) {
            String screenId = ScreenVariableRegistry.extractScreenId(layoutId);
            this.renderer = new JsonScreenRenderer(minecraft, this, layout, screenId);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (renderer != null) {
            renderer.render(graphics, mouseX, mouseY, delta);
        } else {
            super.extractRenderState(graphics/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (renderer == null) {
            super.extractBackground(graphics/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (renderer != null && renderer.mouseClicked(event)) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (renderer != null && renderer.mouseReleased(event)) {
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (renderer != null && renderer.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (renderer != null && renderer.mouseDragged(event, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (renderer != null && renderer.keyPressed(event)) {
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (renderer != null && renderer.charTyped(event)) {
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public void removed() {
        net.alan.gui.widget.StringEditBoxWidget.releaseFocus();
        super.removed();
    }

    @Override
    public void onClose() {
        minecraft.options.save();
        if (closeAction != null) {
            closeAction.run();
        } else if (renderer != null && lastScreen != null) {
            // Esc goes back exactly like the layout's back button (one screen, not to the root)
            renderer.closeScreen();
        } else if (lastScreen != null) {
            McCompat.setScreen(lastScreen);
        } else {
            super.onClose();
        }
    }
}