package dev.sirplancake.client.module.dungeons.automation;

import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.hypixel.Dungeon;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.lang.ref.WeakReference;

object AutoGFSModule : Module {
    private const val COMMAND: String = "gfs ";
    private const val ID_KEY: String = "id";
    private const val INFINITE: String = "INFINITE_";
    private const val MAIN_SLOTS: Int = 36;
    private const val SEND_GAP_TICKS: Int = 50;
    private const val SMALL_STACK: Int = 16;
    private const val FULL_STACK: Int = 64;
    private val START: Set<String> = setOf("[NPC] Mort: Here, I found this map when I first entered the dungeon.", "[NPC] Mort: You should find it useful if you get lost.");
    private val CODES: Regex = Regex("§.");

    override val ID: String = "auto_gfs";
    override val Name: String = "Auto GFS";
    override val Description: String = "Refills pearls, leaps and superboom from your sacks when the run starts.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val Pearls: IntSetting = IntSetting("pearls", SMALL_STACK);
    private val Leaps: IntSetting = IntSetting("leaps", SMALL_STACK);
    private val Superboom: IntSetting = IntSetting("superboom", FULL_STACK);
    override val Stored: List<Setting<*>> = listOf(Pearls, Leaps, Superboom);

    private val Waiting: ArrayDeque<Pair<String, IntSetting>> = ArrayDeque();
    private var RunLevel: WeakReference<ClientLevel?> = WeakReference(null);
    private var Cooldown: Int = 0;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay && Message.string.replace(CODES, "").trim() in START) Refill();
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Keep Stocked" to listOf(
            SettingRows.Slider("Ender Pearls", Pearls, 0, SMALL_STACK),
            SettingRows.Slider("Spirit Leaps", Leaps, 0, SMALL_STACK),
            SettingRows.Slider("Superboom TNT", Superboom, 0, FULL_STACK)
        ));
    }

    private fun Refill() {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        if (!Enabled || Level === RunLevel.get() || !Dungeon.IsDungeon()) return;
        RunLevel = WeakReference(Level);
        Cooldown = 0;
        Waiting.clear();
        Waiting.addAll(listOf("ENDER_PEARL" to Pearls, "SPIRIT_LEAP" to Leaps, "SUPERBOOM_TNT" to Superboom));
    }

    private fun Tick(Game: Minecraft) {
        if (Waiting.isEmpty()) return;
        val Self: LocalPlayer? = Game.player;
        if (!Enabled || Self == null || Game.level !== RunLevel.get()) {
            Waiting.clear();
            return;
        }
        if (Cooldown-- > 0) return;
        while (Waiting.isNotEmpty()) {
            val (Item: String, Amount: IntSetting) = Waiting.removeFirst();
            val Missing: Int = Amount.Value - CountOf(Self.inventory, Item);
            if (Missing <= 0 || CountOf(Self.inventory, INFINITE + Item) > 0) continue;
            Self.connection.sendCommand(COMMAND + Item + " " + Missing);
            Cooldown = SEND_GAP_TICKS;
            return;
        }
    }

    private fun CountOf(Items: Inventory, Item: String): Int {
        return (0 until MAIN_SLOTS).map(Items::getItem).filter {
            Stack: ItemStack -> Stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getStringOr(ID_KEY, "") == Item;
        }.sumOf(ItemStack::getCount);
    }
}