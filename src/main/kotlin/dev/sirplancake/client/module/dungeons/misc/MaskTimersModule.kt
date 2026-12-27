package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.hud.PanelLine;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.profile.ProfileIcons;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.TitleUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.ServerClock;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

object MaskTimersModule : Module {
    private const val TICKS_PER_SECOND: Int = 20;
    private const val TICK_MILLIS: Double = 50.0;
    private const val WAIT_COLOR: Int = 0xFFFACC15.toInt();
    private val CODES: Regex = Regex("§.");
    private val COOLDOWN: Regex = Regex("^Cooldown: (\\d+)s$");

    private class Saver(val Name: String, val Title: String, val Icon: String, val Seconds: Int, val Color: Int, val Shown: BooleanSetting, val Line: Regex) {
        var Total: Int = Seconds * TICKS_PER_SECOND;
        var ReadyAt: Long = 0L;
    }

    override val ID: String = "mask_timers";
    override val Name: String = "Mask Timers";
    override val Description: String = "Shows when Bonzo's Mask, Spirit Mask and the Phoenix pet can save you again.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override val Added: String = "1.2.0";
    override var Enabled: Boolean = false;
    private val Bonzo: BooleanSetting = BooleanSetting("bonzo", true);
    private val Spirit: BooleanSetting = BooleanSetting("spirit", true);
    private val Phoenix: BooleanSetting = BooleanSetting("phoenix", true);
    private val HideReady: BooleanSetting = BooleanSetting("hide_ready", false);
    private val ShowTitle: BooleanSetting = BooleanSetting("title", true);
    private val DungeonsOnly: BooleanSetting = BooleanSetting("dungeons_only", true);
    override val Stored: List<Setting<*>> = listOf(Bonzo, Spirit, Phoenix, HideReady, ShowTitle, DungeonsOnly);

    private val Savers: List<Saver> = listOf(
        Saver("Bonzo's Mask", "Mask Used", "BONZO_MASK", 180, 0xFFC084FC.toInt(), Bonzo, Regex("^Your (?:\\S+ )?Bonzo's Mask saved your life!$")),
        Saver("Spirit Mask", "Mask Used", "SPIRIT_MASK", 30, 0xFFE4E4E7.toInt(), Spirit, Regex("^Second Wind Activated! Your (?:\\S+ )?Spirit Mask saved your life!$")),
        Saver("Phoenix", "Phoenix Used", "PHOENIX", 60, 0xFFF97316.toInt(), Phoenix, Regex("^Your Phoenix Pet saved you from certain death!$"))
    );
    private var LastLevel: ClientLevel? = null;

    override fun Register() {
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> if (Game.level !== LastLevel) Reset(Game.level);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Timers" to listOf(
            SettingRows.Toggle("Bonzo's Mask", Bonzo),
            SettingRows.Toggle("Spirit Mask", Spirit),
            SettingRows.Toggle("Phoenix", Phoenix),
            SettingRows.Toggle("Hide When Ready", HideReady),
            SettingRows.Toggle("Title When Used", ShowTitle),
            SettingRows.Toggle("Dungeons Only", DungeonsOnly)
        ));
    }

    fun IsShown(): Boolean {
        return Enabled && (if (DungeonsOnly.Value) Dungeon.IsDungeon() else HypixelUtil.IsSkyBlock()) && Lines().isNotEmpty();
    }

    fun Lines(): List<PanelLine> {
        val Now: Long = ServerClock.Now;
        return Savers.filter {
            Item: Saver -> Item.Shown.Value && (!HideReady.Value || Item.ReadyAt > Now);
        }.map {
            Item: Saver -> Describe(Item, Item.ReadyAt - Now, Item.Total);
        };
    }

    fun Sample(): List<PanelLine> {
        return Savers.map {
            Item: Saver -> Describe(Item, if (Item.Shown === Spirit) 0L else Item.Seconds * TICKS_PER_SECOND / 2L, Item.Seconds * TICKS_PER_SECOND);
        };
    }

    private fun Describe(Item: Saver, Left: Long, Total: Int): PanelLine {
        val Ready: Boolean = Left <= 0L;
        val Time: String = if (Ready) "Ready" else NumberUtil.Clock((Left + TICKS_PER_SECOND - 1) * TICK_MILLIS);
        return PanelLine(Item.Name, Time, ValueColor = if (Ready) ThemeUtil.LATEST else WAIT_COLOR, Bar = if (Ready) 1.0f else 1.0f - Left.toFloat() / Total, BarColor = Item.Color, Icon = if (Minecraft.getInstance().level == null) null else ProfileIcons.Head(Item.Icon));
    }

    private fun Hear(Text: String) {
        val Used: Saver = Savers.firstOrNull {
            Item: Saver -> Item.Line.matches(Text);
        } ?: return;
        Used.Total = (WornCooldown(Used.Name) ?: Used.Seconds) * TICKS_PER_SECOND;
        Used.ReadyAt = ServerClock.Now + Used.Total;
        if (Enabled && ShowTitle.Value && Used.Shown.Value) TitleUtil.Show(Component.literal(Used.Title).withColor(ARGB.transparent(Used.Color)), TitleUtil.Line("Your ", Used.Name, " saved you!"));
    }

    private fun WornCooldown(Name: String): Int? {
        val Worn: ItemStack = Minecraft.getInstance().player?.getItemBySlot(EquipmentSlot.HEAD) ?: return null;
        if (!Worn.hoverName.string.contains(Name)) return null;
        return Worn.get(DataComponents.LORE)?.lines()?.firstNotNullOfOrNull {
            Line: Component -> COOLDOWN.find(Line.string.replace(CODES, "").trim())?.groupValues?.get(1)?.toIntOrNull();
        };
    }

    private fun Reset(Level: ClientLevel?) {
        LastLevel = Level;
        for (Item: Saver in Savers) Item.ReadyAt = 0L;
    }
}
