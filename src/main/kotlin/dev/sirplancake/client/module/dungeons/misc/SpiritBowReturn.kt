package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

object SpiritBowReturn {
    private const val VOID: String = "Aspect of the Void";
    private const val VOID_ID: String = "ASPECT_OF_THE_VOID";
    private const val ID_KEY: String = "id";
    private const val GONE_TICKS: Int = 2;
    private const val GIVE_UP_TICKS: Int = 40;
    private const val NO_SLOT: Int = -1;

    private var BowSlot: Int = NO_SLOT;
    private var Gone: Int = 0;

    fun Tick(Game: Minecraft, Allowed: Boolean) {
        val Self: LocalPlayer? = Game.player;
        if (Self == null || !Allowed) {
            Reset();
            return;
        }
        val Bag: Inventory = Self.inventory;
        if (SpiritBowPull.IsSpiritBow(Self.mainHandItem)) {
            BowSlot = Bag.selectedSlot;
            Gone = 0;
            return;
        }
        if (BowSlot == NO_SLOT) return;
        Gone++;
        if (Bag.selectedSlot != BowSlot || Gone > GIVE_UP_TICKS) {
            Reset();
            return;
        }
        if (Gone < GONE_TICKS || Game.gui.screen() != null || Game.options.keyUse.isDown) return;
        val Slot: Int = VoidSlot(Bag);
        if (Slot == NO_SLOT) JiggleClient.LOGGER.info("Spirit Bow return: no Aspect of the Void in the hotbar") else Bag.selectedSlot = Slot;
        Reset();
    }

    private fun VoidSlot(Bag: Inventory): Int {
        return (0 until Inventory.getSelectionSize()).firstOrNull {
            Slot: Int -> IsVoid(Bag.getItem(Slot));
        } ?: NO_SLOT;
    }

    private fun IsVoid(Stack: ItemStack): Boolean {
        val ID: String = Stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getStringOr(ID_KEY, "") ?: "";
        return ID == VOID_ID || Stack.hoverName.string.contains(VOID);
    }

    private fun Reset() {
        BowSlot = NO_SLOT;
        Gone = 0;
    }
}