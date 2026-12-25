package dev.sirplancake.client.module.misc.other;

import com.google.gson.JsonObject;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.DiscordLink;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.SkyBlock;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

object DiscordPresenceModule : Module {
    private const val LEVEL: String = "SkyBlock Level";
    private const val PURSE: String = "Purse";
    private const val HELD_ITEM: String = "Held Item";
    private const val NOTHING: String = "Nothing";
    private const val MASTER: Char = 'M';
    private const val TEXT_LIMIT: Int = 128;
    private const val UPDATE_TICKS: Int = 20;
    private const val SETTLE_MILLIS: Long = 3000L;
    private val LINES: List<String> = listOf(LEVEL, PURSE, HELD_ITEM, NOTHING);

    override val ID: String = "discord_presence";
    override val Name: String = "Discord Rich Presence";
    override val Description: String = "Shows in Discord that you're playing SkyBlock, where you are and for how long.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Other";
    override val Added: String = "Next";
    override var Enabled: Boolean = false;
    private val ShowLocation: BooleanSetting = BooleanSetting("show_location", true);
    private val SecondLine: StringSetting = StringSetting("second_line", LEVEL);
    override val Stored: List<Setting<*>> = listOf(ShowLocation, SecondLine);

    private val StartedAt: Long = System.currentTimeMillis();
    private var Ticks: Int = 0;
    private var Place: String = "";
    private var PlaceAt: Long = 0L;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> if (++Ticks % UPDATE_TICKS == 0) Update(Game);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Status" to listOf(
            SettingRows.Toggle("Show Location", ShowLocation),
            SettingRows.Choice("Second Line", SecondLine, LINES)
        ));
    }

    private fun Update(Game: Minecraft) {
        if (!Enabled) return DiscordLink.Show(null);
        val Now: Long = System.currentTimeMillis();
        val Current: String = Place(Game);
        if (Current != Place) {
            Place = Current;
            PlaceAt = Now;
        }
        if (Now - PlaceAt >= SETTLE_MILLIS) DiscordLink.Show(Activity(Game));
    }

    private fun Activity(Game: Minecraft): JsonObject {
        val Times: JsonObject = JsonObject();
        Times.addProperty("start", StartedAt);
        val Made: JsonObject = JsonObject();
        Made.addProperty("details", Place.take(TEXT_LIMIT));
        Detail(Game)?.let {
            Text: String -> Made.addProperty("state", Text.take(TEXT_LIMIT));
        };
        Made.add("timestamps", Times);
        return Made;
    }

    private fun Place(Game: Minecraft): String {
        if (Game.level == null) return "In the menu";
        if (!HypixelUtil.IsSkyBlock()) return if (HypixelUtil.IsHypixel()) "On Hypixel" else "Playing Minecraft";
        val Spot: String? = if (ShowLocation.Value) Spot() else null;
        return if (Spot == null) "Playing SkyBlock" else "SkyBlock: " + Spot;
    }

    private fun Spot(): String? {
        val Floor: String = Dungeon.GetFloor() ?: return SkyBlock.GetIsland();
        return (if (Floor.first() == MASTER) "Master Mode (" else "The Catacombs (") + Floor + ")";
    }

    private fun Detail(Game: Minecraft): String? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return when (SecondLine.Value) {
            LEVEL -> SkyBlock.GetLevel()?.let {
                Level: Int -> "Level " + Level;
            };
            PURSE -> SkyBlock.GetPurse()?.let {
                Coins: Long -> "Purse: " + NumberUtil.Short(Coins.toDouble());
            };
            HELD_ITEM -> Held(Game.player?.mainHandItem ?: ItemStack.EMPTY);
            else -> null;
        };
    }

    private fun Held(Item: ItemStack): String? {
        val Name: String = HypixelUtil.Clean(Item.hoverName.string);
        return if (Item.isEmpty || Name.isEmpty()) null else "Holding " + Name;
    }
}