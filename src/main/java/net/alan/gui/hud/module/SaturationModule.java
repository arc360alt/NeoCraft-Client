package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * AppleSkin-style hunger bar extras: a gold outline for saturation, and a pulsing preview of how much
 * the food in your hand would restore. Drawn from the vanilla food bar hook so it follows the hotbar.
 */
public class SaturationModule extends HudModule {
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");

    private final BooleanSetting saturation = add(new BooleanSetting("saturation", "sirius_ui.setting.show_saturation", true));
    private final BooleanSetting preview = add(new BooleanSetting("preview", "sirius_ui.setting.food_preview", true));
    private final ColorSetting color = add(new ColorSetting("color", "sirius_ui.setting.color", 0xFFFFC21F));

    public SaturationModule() {
        super("saturation", Category.HUD, false);
    }

    @Override public boolean hasHud() { return false; }

    /** Called after vanilla drew the food icons; {@code xRight}/{@code top} are vanilla's own coordinates. */
    public void drawOnFoodBar(GuiGraphicsExtractor g, Player player, int top, int xRight) {
        int food = player.getFoodData().getFoodLevel();
        float sat = player.getFoodData().getSaturationLevel();

        if (preview.get()) {
            ItemStack held = player.getMainHandItem();
            FoodProperties props = held.get(DataComponents.FOOD);
            if (props == null) props = player.getOffhandItem().get(DataComponents.FOOD);
            if (props != null) {
                int after = Math.min(20, food + props.nutrition());
                int alpha = Math.round(255 * (0.35F + 0.35F * (float) Math.sin(System.currentTimeMillis() / 160.0)));
                for (int i = 0; i < 10; i++) {
                    int half = i * 2 + 1;
                    if (half <= food && half + 1 <= food) continue;
                    if (half > after) break;
                    Identifier sprite = half + 1 <= after ? FOOD_FULL : FOOD_HALF;
                    g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, xRight - i * 8 - 9, top, 9, 9, alpha << 24 | 0xFFFFFF);
                }
            }
        }

        if (saturation.get() && sat > 0) {
            int c = color.get();
            for (int i = 0; i < 10; i++) {
                float points = Math.min(2, sat - i * 2);
                if (points <= 0) break;
                int x = xRight - i * 8 - 9;
                // Full outline for 2 points, top + right edge only for 1
                g.fill(x, top, x + 9, top + 1, c);
                g.fill(x + 8, top, x + 9, top + 9, c);
                if (points >= 2) {
                    g.fill(x, top + 8, x + 9, top + 9, c);
                    g.fill(x, top, x + 1, top + 9, c);
                }
            }
        }
    }
}
