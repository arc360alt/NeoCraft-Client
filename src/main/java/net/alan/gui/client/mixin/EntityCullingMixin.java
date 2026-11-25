package net.alan.gui.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.EntityCullingModule;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Entity culling: far entities aren't drawn. (26.3 added a partial-tick argument, so only the entity is captured.) */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityCullingMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void sirius$cullFar(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) Entity entity) {
        if (ClientModules.active("entity_culling") && ClientModules.<EntityCullingModule>get("entity_culling").cull(entity)) {
            cir.setReturnValue(false);
        }
    }
}
