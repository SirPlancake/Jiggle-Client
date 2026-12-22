package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

object SpiritBowPull {
    private const val BOW: String = "Spirit Bow";
    private const val BOW_ID: String = "BOSS_SPIRIT_BOW";
    private const val ID_KEY: String = "id";
    private const val GRACE_TICKS: Int = 10;
    private const val REST_TICKS: Int = 10;
    private const val NEAR: Double = 4.0;
    private const val NO_SLOT: Int = -1;
    private val ZONE: AABB = AABB(26.5, 80.9, 17.5, 28.5, 83.5, 19.5);

    var Pulling: Boolean = false
        private set;
    private var Idle: Int = 0;
    private var Rest: Int = 0;
    private var Switched: Boolean = false;
    private var LastStatus: String = "";

    fun Tick(Game: Minecraft, Allowed: Boolean, MaySwitch: Boolean) {
        val Self: LocalPlayer? = Game.player;
        val Use: KeyMapping = Game.options.keyUse;
        if (Self == null || !Allowed) {
            if (Pulling) Stop(Use);
            Switched = false;
            return;
        }
        val Slot: Int = BowSlot(Self);
        Report(Game, Self, Slot);
        if (Pulling) {
            Watch(Self, Use);
            return;
        }
        if (Rest > 0) Rest--;
        if (Slot == NO_SLOT || !ZONE.contains(Self.position())) {
            Switched = false;
            return;
        }
        if (Rest > 0 || Game.gui.screen() != null || Use.isDown || Self.isUsingItem) return;
        if (Self.inventory.selectedSlot != Slot) {
            if (Switched || !MaySwitch) return;
            Self.inventory.selectedSlot = Slot;
        }
        Switched = true;
        Use.setDown(true);
        Pulling = true;
        Idle = 0;
    }

    private fun Watch(Self: LocalPlayer, Use: KeyMapping) {
        Idle = if (Self.isUsingItem) 0 else Idle + 1;
        if (!Use.isDown || Idle > GRACE_TICKS || !IsSpiritBow(Self.mainHandItem)) Stop(Use);
    }

    private fun Stop(Use: KeyMapping) {
        Use.setDown(false);
        Pulling = false;
        Rest = REST_TICKS;
    }

    private fun BowSlot(Self: LocalPlayer): Int {
        val Items: Inventory = Self.inventory;
        if (IsSpiritBow(Self.mainHandItem)) return Items.selectedSlot;
        return (0 until Inventory.getSelectionSize()).firstOrNull {
            Slot: Int -> IsSpiritBow(Items.getItem(Slot));
        } ?: NO_SLOT;
    }

    fun IsSpiritBow(Stack: ItemStack): Boolean {
        if (!Stack.`is`(Items.BOW)) return false;
        val ID: String = Stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getStringOr(ID_KEY, "") ?: "";
        return ID == BOW_ID || Stack.hoverName.string.contains(BOW);
    }

    private fun Report(Game: Minecraft, Self: LocalPlayer, Slot: Int) {
        if (!ZONE.inflate(NEAR).contains(Self.position())) {
            LastStatus = "";
            return;
        }
        val Status: String = "on block " + ZONE.contains(Self.position()) + ", bow slot " + Slot + ", held slot " + Self.inventory.selectedSlot + ", holding " + Self.mainHandItem.hoverName.string + ", pulling " + Pulling + ", use down " + Game.options.keyUse.isDown + ", drawing " + Self.isUsingItem;
        if (Status == LastStatus) return;
        LastStatus = Status;
        JiggleClient.LOGGER.info("Spirit Bow pull: {}, at {} {} {}", Status, Self.x, Self.y, Self.z);
    }
}