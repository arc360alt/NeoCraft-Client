package net.alan.gui.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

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

    @Accessor("hoveredSlot")
    Slot sirius$getHoveredSlot();
}
