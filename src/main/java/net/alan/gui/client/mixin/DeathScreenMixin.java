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
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin extends Screen {

    @Unique
    private JsonScreenRenderer alan$uiRenderer;

    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private net.minecraft.network.chat.Component causeOfDeath;

    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private net.minecraft.network.chat.Component deathScore;

    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private boolean hardcore;

    protected DeathScreenMixin(net.minecraft.network.chat.Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void alan$onInit(CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        ResourceManager resourceManager = client.getResourceManager();

        Identifier layoutId = JsonScreenRegistry.getLayoutId("deathScreen")
                .orElse(Identifier.fromNamespaceAndPath(Main.MOD_ID, "screens/death_screen.json"));
        ScreenLayout layout = JsonLoader.loadScreenLayout(resourceManager, layoutId);

        if (layout != null) {
            String screenId = ScreenVariableRegistry.extractScreenId(layoutId);
            this.alan$uiRenderer = new JsonScreenRenderer(client, this, layout, screenId);
            // Vanilla's own death message and score, for ${death_cause} / ${death_score} / ${death_title_key} in the layout
            alan$uiRenderer.putDynamicVar("death_cause", causeOfDeath != null ? causeOfDeath.getString() : "");
            alan$uiRenderer.putDynamicVar("death_score", deathScore != null ? deathScore.getString() : "");
            alan$uiRenderer.putDynamicVar("death_title_key", hardcore ? "deathScreen.title.hardcore" : "deathScreen.title");
        }
    }

    @Unique
    private boolean alan$isActive() {
        return alan$uiRenderer != null && Config.ENABLE_CUSTOM_UI.get();
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void onRender(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (alan$isActive()) {
            alan$uiRenderer.render(graphics, mouseX, mouseY, delta);
            ci.cancel();
        }
    }

    @Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
    private void onBackground(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/, CallbackInfo ci) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        if (alan$isActive()) {
            ci.cancel();
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void alan$onMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (alan$isActive()) {
            cir.setReturnValue(alan$uiRenderer.mouseClicked(event));
        }
    }
}
