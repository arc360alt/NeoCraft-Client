package net.alan.gui.hud.module;

import net.alan.gui.hud.HudModule;
import net.alan.gui.hud.setting.BooleanSetting;
import net.alan.gui.hud.setting.ColorSetting;
import net.alan.gui.hud.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Flashes the screen edges when the held tool (or worn armour) is about to break. */
public class DurabilityWarningModule extends HudModule {
    private final NumberSetting threshold = add(new NumberSetting("threshold", "sirius_ui.setting.durability_threshold", 10, 1, 50, 1));
    private final ColorSetting color = add(new ColorSetting("color", "sirius_ui.setting.color", 0xFFFF3B3B));
    private final BooleanSetting armor = add(new BooleanSetting("armor", "sirius_ui.setting.include_armor", false));
    private final BooleanSetting text = add(new BooleanSetting("text", "sirius_ui.setting.show_warning_text", true));
    private final BooleanSetting sound = add(new BooleanSetting("sound", "sirius_ui.setting.warning_sound", true));

    // Item that already played the warning sound, so it plays once per item
    private ItemStack warned = ItemStack.EMPTY;

    public DurabilityWarningModule() {
        super("durability_warning", Category.UTILITY, false);
    }

    @Override public boolean hasHud() { return false; }

    /** The first worn-out item, or empty. */
    private ItemStack lowItem(LocalPlayer p) {
        if (isLow(p.getMainHandItem())) return p.getMainHandItem();
        if (isLow(p.getOffhandItem())) return p.getOffhandItem();
        if (armor.get()) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                if (isLow(p.getItemBySlot(slot))) return p.getItemBySlot(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean isLow(ItemStack s) {
        if (s.isEmpty() || !s.isDamageableItem()) return false;
        int left = s.getMaxDamage() - s.getDamageValue();
        return left * 100.0 / s.getMaxDamage() <= threshold.get();
    }

    @Override
    public void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        ItemStack low = lowItem(p);
        if (!low.isEmpty() && !ItemStack.isSameItem(low, warned) && sound.get()) {
            Minecraft.getInstance().getSoundManager().play(net.alan.gui.util.McCompat.uiSound(SoundEvents.NOTE_BLOCK_PLING, 0.6F));
        }
        warned = low.isEmpty() ? ItemStack.EMPTY : low.copy();
    }

    @Override
    public void renderOverlay(GuiGraphicsExtractor g, float delta) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        ItemStack low = lowItem(p);
        if (low.isEmpty()) return;

        // Pulsing glow along the screen edges
        float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 180.0));
        int maxAlpha = Math.round(((color.get() >>> 24) / 255F) * (90 + 110 * pulse));
        int rgb = color.get() & 0xFFFFFF;
        int w = g.guiWidth(), h = g.guiHeight(), edge = 14;
        int solid = maxAlpha << 24 | rgb, clear = rgb;
        g.fillGradient(0, 0, w, edge, solid, clear);
        g.fillGradient(0, h - edge, w, h, clear, solid);
        for (int i = 0; i < edge; i++) {
            int a = Math.round(maxAlpha * (1 - i / (float) edge));
            g.fill(i, 0, i + 1, h, a << 24 | rgb);
            g.fill(w - i - 1, 0, w - i, h, a << 24 | rgb);
        }

        if (text.get()) {
            Font font = Minecraft.getInstance().font;
            int left = low.getMaxDamage() - low.getDamageValue();
            String msg = I18n.get("sirius_ui.durability_warning.text", low.getHoverName().getString(), left);
            int y = h - 72;
            g.text(font, msg, (w - font.width(msg)) / 2, y, 0xFF000000 | rgb, true);
        }
    }
}
