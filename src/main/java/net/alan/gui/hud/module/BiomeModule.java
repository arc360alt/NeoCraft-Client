package net.alan.gui.hud.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;

/** Biome you are standing in. */
public class BiomeModule extends TextModule {

    public BiomeModule() {
        super("biome", false, 0F, 0.3F);
    }

    @Override
    protected String value() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return null;
        return mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
                .map(key -> {
                    String translationKey = "biome." + key.identifier().getNamespace() + "." + key.identifier().getPath();
                    return net.minecraft.locale.Language.getInstance().has(translationKey) ? I18n.get(translationKey) : key.identifier().getPath();
                })
                .orElse("?");
    }

    @Override
    protected String previewValue() {
        return "Plains";
    }
}
