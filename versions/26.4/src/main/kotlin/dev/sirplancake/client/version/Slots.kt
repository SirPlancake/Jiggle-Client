package dev.sirplancake.client.version;

import dev.sirplancake.client.mixin.HoveredSlotAccessor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

object Slots {
    fun Hovered(Open: AbstractContainerScreen<*>): Slot? {
        return (Open as HoveredSlotAccessor).HoveredWidget()?.slot();
    }
}