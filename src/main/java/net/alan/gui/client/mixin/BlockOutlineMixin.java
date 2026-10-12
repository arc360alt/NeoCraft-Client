package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.BlockOutlineModule;
import net.alan.gui.util.MixinTargets;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Custom block outline colour and thickness. */
@Mixin(LevelRenderer.class)
public abstract class BlockOutlineMixin {
    @ModifyVariable(method = MixinTargets.HIT_OUTLINE, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int sirius$outlineColor(int color) {
        return ClientModules.active("block_outline") ? ClientModules.<BlockOutlineModule>get("block_outline").color() : color;
    }

    @ModifyVariable(method = MixinTargets.HIT_OUTLINE, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float sirius$outlineWidth(float width) {
        return ClientModules.active("block_outline") ? ClientModules.<BlockOutlineModule>get("block_outline").thickness() : width;
    }
}
