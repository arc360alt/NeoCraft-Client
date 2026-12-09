package net.alan.gui.widget;

import net.alan.gui.util.GuiCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Drop-in replacement for a vanilla button that draws with SIRIUS Ui's button sprites.
 * Clicks are forwarded to the original button so its vanilla behaviour is kept.
 */
public class SiriusButton extends Button {
    private static final Identifier NORMAL = Identifier.fromNamespaceAndPath("sirius_ui", "buttons/default_button");
    private static final Identifier HIGHLIGHTED = Identifier.fromNamespaceAndPath("sirius_ui", "buttons/default_button_highlighted");
    private static final Identifier DISABLED = Identifier.fromNamespaceAndPath("sirius_ui", "buttons/default_button_disabled");

    private final Button delegate;

    public SiriusButton(Button delegate) {
        super(delegate.getX(), delegate.getY(), delegate.getWidth(), delegate.getHeight(), delegate.getMessage(),
                button -> {}, DEFAULT_NARRATION);
        this.delegate = delegate;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        delegate.onPress(input);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics/*? if <26.4 {*/, int mouseX, int mouseY, float delta/*?}*/) {
        /*? if >=26.4 {*//*int mouseX = graphics.mouseX(), mouseY = graphics.mouseY(); float delta = graphics.partialTicks();*//*?}*/
        Identifier sprite = !this.active ? DISABLED : (this.isHovered() || this.isFocused()) ? HIGHLIGHTED : NORMAL;
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, getX(), getY(), getWidth(), getHeight());
        int color = this.active ? 0xFFE0E4EA : 0xFF6B7380;
        GuiCompat.drawCenteredFitted(graphics, Minecraft.getInstance().font, getMessage(),
                getX(), getY(), getWidth(), getHeight(), color);
    }
}
