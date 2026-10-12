package net.alan.gui.client.mixin;

import net.alan.gui.hud.ClientModules;
import net.alan.gui.hud.module.TimeChangerModule;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Time changer: the client-side world clocks report the chosen time. Clock instances were split out in 26.3. */
//? if >=26.3 {
/*@Mixin(targets = "net.minecraft.client.ClientClockManager$ClientClockInstance")
*///?} else {
@Mixin(net.minecraft.client.ClientClockManager.class)
//?}
public abstract class ClockMixin {
    //? if >=26.3 {
    /*@Inject(method = "totalTicks", at = @At("RETURN"), cancellable = true)
    private void sirius$timeChanger(CallbackInfoReturnable<Long> cir) {
    *///?} else {
    @Inject(method = "getTotalTicks", at = @At("RETURN"), cancellable = true)
    private void sirius$timeChanger(net.minecraft.core.Holder<net.minecraft.world.clock.WorldClock> clock, CallbackInfoReturnable<Long> cir) {
    //?}
        if (ClientModules.active("time_changer")) {
            cir.setReturnValue(ClientModules.<TimeChangerModule>get("time_changer").apply(cir.getReturnValue()));
        }
    }
}
