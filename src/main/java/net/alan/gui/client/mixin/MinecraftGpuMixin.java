package net.alan.gui.client.mixin;

import net.alan.gui.util.MixinTargets;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.SystemUsageModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Minecraft only times GPU frames while the F3 "GPU utilization" line is shown. Keep the timing on
 * while the System Usage module displays GPU use as well.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftGpuMixin {
    @ModifyExpressionValue(method = "renderFrame", at = @At(value = "INVOKE",
            target = MixinTargets.DEBUG_ENTRY_ENABLED))
    private boolean sirius$timeGpuForSystemUsage(boolean original) {
        if (original) return true;
        SystemUsageModule module = ClientModules.get("system_usage");
        return module != null && ClientModules.active("system_usage") && module.wantsGpu();
    }
}
