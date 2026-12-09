package net.alan.gui.client.mixin;

import net.alan.gui.Config;
import net.alan.gui.Main;
import net.alan.gui.context.ScreenVariableRegistry;
import net.alan.gui.data.screen.ScreenLayout;
import net.alan.gui.registry.JsonScreenRegistry;
import net.alan.gui.render.screen.JsonScreenRenderer;
import net.alan.gui.util.JsonLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    @Unique
    private JsonScreenRenderer sirius$uiRenderer;

    protected TitleScreenMixin(net.minecraft.network.chat.Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void sirius$onInit(CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        ResourceManager rm = client.getResourceManager();

        Identifier layoutId = JsonScreenRegistry.getLayoutId("titleScreen")
                .orElse(Identifier.fromNamespaceAndPath(Main.MOD_ID, "screens/title_screen.json"));
        ScreenLayout layout = JsonLoader.loadScreenLayout(rm, layoutId);

        if (layout != null) {
            String screenId = ScreenVariableRegistry.extractScreenId(layoutId);
            this.sirius$uiRenderer = new JsonScreenRenderer(client, (TitleScreen) (Object) this, layout, screenId);
        }
    }

    @Unique
    private boolean sirius$isActive() {
        return sirius$uiRenderer != null && Config.ENABLE_CUSTOM_UI.get();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void sirius$onRender(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (sirius$isActive()) {
            sirius$uiRenderer.render(graphics, mouseX, mouseY, delta);
            ci.cancel();
        }
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void sirius$onBackground(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (sirius$isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void sirius$onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (sirius$isActive()) {
            boolean handled = sirius$uiRenderer.mouseClicked(event);
            cir.setReturnValue(handled);
            cir.cancel();
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (sirius$isActive()) {
            return sirius$uiRenderer.mouseReleased(event);
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (sirius$isActive()) {
            return sirius$uiRenderer.mouseDragged(event, dragX, dragY);
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (sirius$isActive()) {
            return sirius$uiRenderer.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (sirius$isActive()) {
            // Keys the layout doesn't use (e.g. Escape to close) still get vanilla handling
            if (sirius$uiRenderer.keyPressed(event)) return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (sirius$isActive()) {
            return sirius$uiRenderer.charTyped(event);
        }
        return super.charTyped(event);
    }
}
