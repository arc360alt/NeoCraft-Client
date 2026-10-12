package net.alan.gui.client.mixin;

import net.alan.gui.Config;
import net.alan.gui.render.CornerLogo;
import net.alan.gui.render.container.SpriteOverrides;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/** Applies sprite_overrides.json to the GUI sprite atlas, which every widget sprite is drawn from. */
@Mixin(TextureAtlas.class)
public abstract class TextureAtlasMixin {
    @Shadow
    private Map<Identifier, TextureAtlasSprite> texturesByName;

    @Shadow
    public abstract Identifier location();

    @ModifyVariable(method = "getSprite", at = @At("HEAD"), argsOnly = true)
    private Identifier sirius$overrideGuiSprite(Identifier sprite) {
        if (!Config.ENABLE_CUSTOM_UI.get() || !AtlasIds.GUI.equals(location())) {
            return sprite;
        }
        Identifier replacement = SpriteOverrides.get(sprite);
        // Only swap when the replacement was actually stitched into the atlas
        return replacement != null && texturesByName.containsKey(replacement) ? replacement : sprite;
    }

    @Inject(method = "upload", at = @At("TAIL"))
    private void sirius$reloadOverrides(CallbackInfo ci) {
        if (AtlasIds.GUI.equals(location())) {
            SpriteOverrides.invalidate();
            CornerLogo.invalidate();
        }
    }
}
