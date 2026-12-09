package net.alan.gui.widget;

import net.alan.gui.util.GuiCompat;
import net.alan.gui.context.RenderContext;
import net.alan.gui.data.widget.EditBoxProps;
import net.alan.gui.data.widget.LayoutProps;
import net.alan.gui.render.screen.BackgroundRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.Map;

public class StringEditBoxWidget extends BaseWidget {
    private final EditBoxProps props;
    private final EditBox editBox;
    private final String stateKey;
    private boolean isFocused;
    // Only one edit box may hold focus, otherwise typing goes into every box that was clicked
    private static StringEditBoxWidget focusedBox;

    public StringEditBoxWidget(String id, LayoutProps layout, Map<String, String> variables, Map<String, String> member, EditBoxProps props) {
        this(id, layout, variables, member, props, null);
    }

    public StringEditBoxWidget(String id, LayoutProps layout, Map<String, String> variables, Map<String, String> member, EditBoxProps props, String stateKey) {
        super(id, layout, variables, member);
        this.props = props;
        this.stateKey = stateKey;

        Minecraft minecraft = Minecraft.getInstance();
        Component hint = props.hint() != null
                ? Component.translatable(props.hint())
                : Component.empty();

        int color = BackgroundRenderer.parseColor(props.textColor());

        this.editBox = new EditBox(minecraft.font, 0, 0, 100, 20, Component.empty());
        this.editBox.setMaxLength(props.maxLength());
        this.editBox.setBordered(props.bordered());
        this.editBox.setHint(hint);
        this.editBox.setValue(props.initialValue() != null ? props.initialValue() : "");
        this.editBox.setTextColor(color);

        this.editBox.setResponder(newValue -> {
            this.member.put("edit_value", newValue);
        });
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                       RenderContext context, int mouseX, int mouseY, float delta) {
        if (!layout.visible()) return;

        RenderContext mergedCtx = mergeContext(context);
        WidgetDimension dim = computeLayout(mergedCtx, width, height);
        Map<String, Integer> vars = buildNumericVars(mergedCtx, width, height, dim.w, dim.h);
        if (!checkCondition(vars)) return;
        int screenX = x + dim.x;
        int screenY = y + dim.y;

        editBox.setRectangle(dim.w, dim.h, screenX, screenY);
        editBox.extractRenderState(graphics/*? if <26.4 {*/, mouseX, mouseY, delta/*?}*/);

        if (stateKey != null && mergedCtx.sharedState() != null) {
            mergedCtx.sharedState().put(stateKey, editBox.getValue());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button,
                                RenderContext context, int x, int y, int width, int height) {
        if (!layout.visible() || !layout.enabled()) return false;

        RenderContext mergedCtx = mergeContext(context);
        WidgetDimension dim = computeLayout(mergedCtx, width, height);
        Map<String, Integer> vars = buildNumericVars(mergedCtx, width, height, dim.w, dim.h);
        if (!checkCondition(vars)) return false;
        int screenX = x + dim.x;
        int screenY = y + dim.y;

        editBox.setRectangle(dim.w, dim.h, screenX, screenY);
        boolean hit = editBox.isMouseOver(mouseX, mouseY);
        if (hit) {
            if (!isFocused) setFocused(true);
        } else if (isFocused) {
            setFocused(false);
        }
        GuiCompat.mouseClicked(editBox, mouseX, mouseY, button);
        return hit;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers,
                              RenderContext context, int x, int y, int width, int height) {
        if (!layout.visible() || !layout.enabled()) return false;
        return GuiCompat.keyPressed(editBox, keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers,
                             RenderContext context, int x, int y, int width, int height) {
        if (!layout.visible() || !layout.enabled()) return false;
        return GuiCompat.charTyped(editBox, codePoint, modifiers);
    }

    @Override
    public void setFocused(boolean focused) {
        if (focused && focusedBox != null && focusedBox != this) {
            focusedBox.setFocused(false);
        }
        if (focused) {
            focusedBox = this;
        } else if (focusedBox == this) {
            focusedBox = null;
        }
        this.isFocused = focused;
        this.editBox.setFocused(focused);
        if (focused) {
            playFocusSound();
        }
    }

    /** Unfocuses whichever edit box holds focus (used when its screen goes away). */
    public static void releaseFocus() {
        if (focusedBox != null) focusedBox.setFocused(false);
    }

    @Override
    public boolean isWidgetFocused() {
        return isFocused;
    }
}