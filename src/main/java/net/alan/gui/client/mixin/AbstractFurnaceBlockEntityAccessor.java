package net.alan.gui.client.mixin;

import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Furnace timers (lit time, cook progress) for the "What Am I Looking At" overlay in singleplayer. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceBlockEntityAccessor {
    @Accessor("dataAccess")
    ContainerData sirius$getDataAccess();
}
