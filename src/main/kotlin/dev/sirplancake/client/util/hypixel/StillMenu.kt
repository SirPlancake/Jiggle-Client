package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.AnimationUtil;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import java.lang.ref.WeakReference;

class StillMenu {
    companion object {
        private const val SETTLE_SECONDS: Float = 0.06f;
    }

    private var Open: WeakReference<Screen?> = WeakReference(null);
    private var Stacks: List<ItemStack> = listOf();
    private var ChangedAt: Long = 0L;
    var Settled: Boolean = false
        private set;

    fun IsNew(Shown: Screen): Boolean {
        return Shown !== Open.get();
    }

    fun Forget() {
        Settled = false;
    }

    fun Read(Shown: AbstractContainerScreen<*>, Size: Int): List<ItemStack>? {
        val Menu: AbstractContainerMenu = Shown.menu;
        val Now: List<ItemStack> = (0 until Size).map {
            Slot: Int -> Menu.getSlot(Slot).item;
        };
        if (IsNew(Shown) || Now.size != Stacks.size || Now.indices.any {
            Slot: Int -> Now[Slot] !== Stacks[Slot];
        }) {
            Open = WeakReference(Shown);
            Stacks = Now;
            ChangedAt = System.nanoTime();
            Settled = false;
        }
        val Empty: Boolean = Now.take(Terminals.ContainerSize(Menu)).all(ItemStack::isEmpty);
        if (Settled || Empty || !Menu.carried.isEmpty || AnimationUtil.SecondsSince(ChangedAt) < SETTLE_SECONDS) return null;
        Settled = true;
        return Now;
    }
}
