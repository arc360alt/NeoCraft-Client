package net.alan.gui.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int sirius$getLeftPos();

    @Accessor("topPos")
    int sirius$getTopPos();

    @Accessor("imageWidth")
    int sirius$getImageWidth();

    @Accessor("imageHeight")
    int sirius$getImageHeight();

    // 26.4 turned slots into SlotWidgets; the hovered one is only reachable through a method
    //? if >=26.4 {
    /*@Invoker("getHoveredSlot")
    net.minecraft.client.gui.components.inventory.SlotWidget sirius$getHoveredSlot();
    *///?} else {
    @Accessor("hoveredSlot")
    Slot sirius$getHoveredSlot();
    //?}
}
