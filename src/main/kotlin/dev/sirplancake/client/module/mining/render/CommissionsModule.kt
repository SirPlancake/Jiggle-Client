package dev.sirplancake.client.module.mining.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.hud.PanelLine;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.TitleUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;

object CommissionsModule : Module {
    private const val CHECK_TICKS: Int = 10;
    private const val HEADER: String = "Commissions:";
    private const val COLUMN: String = "Info";
    private const val FULL: Float = 100.0f;
    private const val BAR_COLOR: Int = 0xFF38BDF8.toInt();
    private val ENTRY: Regex = Regex("^(.+): (?:DONE|([\\d.]+)%)$");
    private val SAMPLE: Map<String, Float> = linkedMapOf("Mithril Miner" to 64.0f, "Goblin Slayer" to FULL, "Upper Mines Titanium" to 30.0f, "Glacite Walker Slayer" to 82.0f);

    override val ID: String = "commissions";
    override val Name: String = "Commissions";
    override val Description: String = "Shows your mining commissions on screen. Needs the Commissions widget in the tab list, which you turn on with /widgets.";
    override val Category: Int = Module.MINING;
    override val Tab: String = "Rendering";
    override val Added: String = "1.2.0";
    override var Enabled: Boolean = false;
    private val ShowBars: BooleanSetting = BooleanSetting("bars", true);
    private val ShowDone: BooleanSetting = BooleanSetting("finished", true);
    private val ShowTitle: BooleanSetting = BooleanSetting("title", true);
    override val Stored: List<Setting<*>> = listOf(ShowBars, ShowDone, ShowTitle);

    private var Active: Map<String, Float> = mapOf();
    private var LastLevel: ClientLevel? = null;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Commissions" to listOf(
            SettingRows.Toggle("Progress Bars", ShowBars),
            SettingRows.Toggle("Show Finished", ShowDone),
            SettingRows.Toggle("Title When Done", ShowTitle)
        ));
    }

    fun IsShown(): Boolean {
        return Enabled && Lines().size > 1;
    }

    fun Lines(): List<PanelLine> {
        return Describe(Active);
    }

    fun Sample(): List<PanelLine> {
        return Describe(SAMPLE);
    }

    private fun Tick(Game: Minecraft) {
        if (Game.level !== LastLevel) {
            LastLevel = Game.level;
            Active = mapOf();
        }
        if (!Enabled || Game.level == null || (Game.player?.tickCount ?: 1) % CHECK_TICKS != 0) return;
        val Before: Map<String, Float> = Active;
        Active = if (HypixelUtil.IsSkyBlock()) Read(HypixelUtil.GetSortedTabList()) else mapOf();
        for ((Name: String, Progress: Float) in Active) if (Progress >= FULL && (Before[Name] ?: FULL) < FULL) Celebrate(Name);
    }

    fun Read(Tab: List<String>): Map<String, Float> {
        return Tab.dropWhile {
            Line: String -> Line != HEADER;
        }.drop(1).filter {
            Line: String -> Line != COLUMN;
        }.map(ENTRY::find).takeWhile {
            Match: MatchResult? -> Match != null;
        }.filterNotNull().associate {
            Match: MatchResult -> Match.groupValues[1] to (Match.groupValues[2].toFloatOrNull() ?: FULL);
        };
    }

    private fun Celebrate(Name: String) {
        if (ShowTitle.Value) TitleUtil.Show(Component.literal("Commission Done").withStyle(ChatFormatting.GREEN), TitleUtil.Line("You finished ", Name));
    }

    private fun Describe(Shown: Map<String, Float>): List<PanelLine> {
        return listOf(PanelLine(HEADER.dropLast(1), Color = ThemeUtil.MUTED_FOREGROUND)) + Shown.entries.filter {
            Entry: Map.Entry<String, Float> -> ShowDone.Value || Entry.value < FULL;
        }.mapIndexed {
            Index: Int, Entry: Map.Entry<String, Float> -> Line(Entry.key, Entry.value, Index == 0);
        };
    }

    private fun Line(Name: String, Progress: Float, First: Boolean): PanelLine {
        val Finished: Boolean = Progress >= FULL;
        val Value: String = if (Finished) "Done" else Progress.toString().removeSuffix(".0") + "%";
        return PanelLine(Name, Value, ValueColor = if (Finished) ThemeUtil.LATEST else ThemeUtil.MUTED_FOREGROUND, Bar = if (ShowBars.Value) Progress / FULL else null, BarColor = if (Finished) ThemeUtil.LATEST else BAR_COLOR, Ruled = First);
    }
}
