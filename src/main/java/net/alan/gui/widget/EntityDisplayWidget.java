package net.alan.gui.widget;

import net.alan.gui.context.RenderContext;
import net.alan.gui.data.widget.LayoutProps;
import net.alan.gui.entity.PlayerPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;

public class EntityDisplayWidget extends BaseWidget {

    private final String entityType;
    private final float scale;
    private final boolean lookAtMouse;
    private final String animState;
    private final float walkSpeed;
    private final float walkAmplitude;
    private final boolean attackEnabled;
    private final float offsetX;
    private final float offsetY;
    private final float lookSensitivityX;
    private final float lookSensitivityY;

    private PlayerPreview preview;

    public EntityDisplayWidget(String id, LayoutProps layout, Map<String, String> variables, Map<String, String> member,
                                String entityType, float scale, boolean lookAtMouse,
                                String animState, float walkSpeed, float walkAmplitude, boolean attackEnabled,
                                float offsetX, float offsetY, float lookSensitivityX, float lookSensitivityY) {
        super(id, layout, variables, member);
        this.entityType = entityType;
        this.scale = scale;
        this.lookAtMouse = lookAtMouse;
        this.animState = animState;
        this.walkSpeed = walkSpeed;
        this.walkAmplitude = walkAmplitude;
        this.attackEnabled = attackEnabled;
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.lookSensitivityX = lookSensitivityX;
        this.lookSensitivityY = lookSensitivityY;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                        RenderContext context, int mouseX, int mouseY, float delta) {
        if (width <= 0 || height <= 0 || !layout.visible()) return;

        RenderContext mergedCtx = mergeContext(context);
        WidgetDimension dim = computeLayout(mergedCtx, width, height);
        Map<String, Integer> vars = buildNumericVars(mergedCtx, width, height, dim.w, dim.h);
        if (!checkCondition(vars)) return;
        int screenX = x + dim.x;
        int screenY = y + dim.y;

        EntityRenderState renderState = createRenderState();
        if (renderState == null) return;

        float centerX = screenX + dim.w / 2.0F + offsetX;
        float centerY = screenY + dim.h / 2.0F + offsetY;

        float angleX, angleY;
        if (lookAtMouse) {
            angleX = (centerX - mouseX) / (float) dim.w * lookSensitivityX;
            angleY = (centerY - mouseY) / (float) dim.h * lookSensitivityY;
        } else {
            float time = (System.currentTimeMillis() % 10000) / 10000.0F;
            angleX = (float) Math.sin(time * Math.PI * 2) * 0.15F;
            angleY = 0.0f;
        }

        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf cameraOrientation = new Quaternionf().rotateX(angleY * 20.0F * (float) (Math.PI / 180.0));
        pose.mul(cameraOrientation);

        float entityScale = 1.0F;
        if (renderState instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F + angleX * 20.0F;
            living.yRot = angleX * 20.0F;
            living.xRot = -angleY * 20.0F;
            entityScale = living.scale;
        }
        renderState.nameTag = null;
        renderState.lightCoords = 0xF000F0;

        float renderScale = Math.round(scale) / entityScale;
        Vector3f translate = new Vector3f(0.0F, renderState.boundingBoxHeight / 2.0F, 0.0F);

        int x0 = Math.round(centerX - dim.w / 2.0F);
        int y0 = Math.round(centerY - dim.h / 2.0F);
        graphics.entity(renderState, renderScale, translate, pose, cameraOrientation,
                x0, y0, x0 + dim.w, y0 + dim.h);
    }

    /**
     * In a world the real player is shown; otherwise an animated preview of the player's skin.
     */
    private EntityRenderState createRenderState() {
        if (!"player".equals(entityType)) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            return mc.getEntityRenderDispatcher().getRenderer(mc.player).createRenderState(mc.player, 1.0F);
        }
        if (preview == null) {
            preview = new PlayerPreview();
        }
        preview.setAnimationConfig(animState, walkSpeed, walkAmplitude, attackEnabled);
        preview.updateAnimation();
        return preview.createRenderState();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button,
                                RenderContext context, int x, int y, int width, int height) {
        if (!attackEnabled) return false;

        RenderContext mergedCtx = mergeContext(context);
        WidgetDimension dim = computeLayout(mergedCtx, width, height);
        Map<String, Integer> vars = buildNumericVars(mergedCtx, width, height, dim.w, dim.h);
        if (!checkCondition(vars)) return false;
        int screenX = x + dim.x;
        int screenY = y + dim.y;

        if (button == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT && mouseX >= screenX && mouseX <= screenX + dim.w
                && mouseY >= screenY && mouseY <= screenY + dim.h) {
            if (preview != null && Minecraft.getInstance().player == null) {
                preview.triggerSwing();
            }
            return true;
        }
        return false;
    }
}
