package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

import java.util.ArrayList;
import java.util.List;

/** Active potion effects with icon, level and time left. */
public class PotionsModule extends HudModule {
    public final BooleanSetting hideVanilla = add(new BooleanSetting("hide_vanilla", "sirius_ui.setting.hide_vanilla_effects", true));
    private final BooleanSetting showTime = add(new BooleanSetting("show_time", "sirius_ui.setting.show_time", true));
    private final BoxStyle style = new BoxStyle(this, this::add);

    public PotionsModule() {
        super("potions", Category.HUD, false, 1.0F, 0.45F);
    }

    @Override
    public void render(GuiGraphicsExtractor g, float delta, boolean preview) {
        Font font = Minecraft.getInstance().font;
        List<String[]> rows = new ArrayList<>();
        List<Identifier> icons = new ArrayList<>();
        if (Minecraft.getInstance().player != null) {
            for (MobEffectInstance effect : Minecraft.getInstance().player.getActiveEffects()) {
                if (!effect.showIcon()) continue;
                Holder<MobEffect> holder = effect.getEffect();
                String name = holder.value().getDisplayName().getString();
                if (effect.getAmplifier() > 0) name += " " + I18n.get("enchantment.level." + (effect.getAmplifier() + 1));
                rows.add(new String[]{name, duration(effect)});
                Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(holder.value());
                icons.add(id != null ? id.withPrefix("mob_effect/") : null);
            }
        }
        if (rows.isEmpty() && preview) {
            rows.add(new String[]{I18n.get("effect.minecraft.speed") + " II", "1:30"});
            icons.add(Identifier.withDefaultNamespace("mob_effect/speed"));
            rows.add(new String[]{I18n.get("effect.minecraft.strength"), "3:00"});
            icons.add(Identifier.withDefaultNamespace("mob_effect/strength"));
        }
        if (rows.isEmpty()) { width = 60; height = 20; return; }

        int textW = 0;
        for (String[] r : rows) textW = Math.max(textW, font.width(r[0]));
        width = 18 + 4 + textW + 6;
        int rowH = showTime.get() ? 20 : 14;
        height = rows.size() * rowH + 4;
        style.box(g, 0, 0, width, height);
        for (int i = 0; i < rows.size(); i++) {
            int y = 2 + i * rowH;
            Identifier icon = icons.get(i);
            if (icon != null) g.blitSprite(RenderPipelines.GUI_TEXTURED, icon, 2, y + (rowH - 18) / 2 + 1, 18, 18);
            g.text(font, rows.get(i)[0], 24, y + (showTime.get() ? 1 : 3), style.textColor.get(), true);
            if (showTime.get()) {
                g.text(font, rows.get(i)[1], 24, y + 10, 0xFF8A93A3, true);
            }
        }
    }

    private static String duration(MobEffectInstance effect) {
        if (effect.isInfiniteDuration()) return "∞";
        int s = effect.getDuration() / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }
}
