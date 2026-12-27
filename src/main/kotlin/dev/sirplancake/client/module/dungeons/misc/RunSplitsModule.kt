package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.hud.PanelLine;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.ChatTarget;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import java.lang.ref.WeakReference;

object RunSplitsModule : Module {
    private const val SECOND_MILLIS: Double = 1000.0;
    private const val NOW_COLOR: Int = 0xFFFACC15.toInt();
    private const val BEST_COLOR: Int = 0xFFFF55FF.toInt();
    private const val WAITING_COLOR: Int = 0xFF71717A.toInt();
    private const val MISSING: String = "-";
    private const val ENTRANCE: String = "E";
    private const val SAMPLE_FLOOR: String = "F7";
    private const val SAMPLE_START: Long = 0L;
    private const val SAMPLE_NOW: Long = 188_400L;
    private val SAMPLE_TIMES: List<Long> = listOf(48_200L, 96_900L, 123_400L, 151_000L);
    private val SAMPLE_BEST: List<Long> = listOf(49_500L, 94_800L, 124_200L, 152_900L, 199_000L, 242_700L, 264_000L, 298_300L);
    private val CODES: Regex = Regex("§.");

    override val ID: String = "run_splits";
    override val Name: String = "Run Splits";
    override val Description: String = "Times each part of a dungeon run and compares it with your best run on that floor.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override val Added: String = "1.2.0";
    override var Enabled: Boolean = false;
    private val Compare: BooleanSetting = BooleanSetting("compare", true);
    private val Upcoming: BooleanSetting = BooleanSetting("upcoming", true);
    private val Announce: BooleanSetting = BooleanSetting("announce", true);
    private val SendParty: BooleanSetting = BooleanSetting("party", false);
    private val Records: SplitRecords = SplitRecords();
    override val Stored: List<Setting<*>> = listOf(Compare, Upcoming, Announce, SendParty, Records.Saved);

    private var Run: SplitRun? = null;
    private var RunLevel: WeakReference<ClientLevel?> = WeakReference(null);

    override fun Register() {
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> if (!Enabled || Game.level !== RunLevel.get()) Run = null;
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Splits" to listOf(
            SettingRows.Toggle("Compare With Best", Compare),
            SettingRows.Toggle("Upcoming Parts", Upcoming),
            SettingRows.Toggle("New Bests In Chat", Announce),
            SettingRows.Toggle("Send To Party", SendParty)
        ));
    }

    fun IsRunning(): Boolean {
        return Enabled && Run != null;
    }

    fun Lines(): List<PanelLine> {
        val Active: SplitRun = Run ?: return Sample();
        return Describe(Active, Active.Times.last() ?: (System.currentTimeMillis() - Active.StartedAt), Records.BestRun(Active.Floor, Active.Parts.size));
    }

    fun Sample(): List<PanelLine> {
        val Shown: SplitRun = SplitRun(SAMPLE_FLOOR, SAMPLE_START);
        SAMPLE_TIMES.forEachIndexed {
            Index: Int, Time: Long -> Shown.Times[Index] = Time;
        };
        return Describe(Shown, SAMPLE_NOW, SAMPLE_BEST, SAMPLE_TIMES.size);
    }

    private fun Hear(Text: String) {
        if (!Enabled) return;
        val Now: Long = System.currentTimeMillis();
        if (Text == SplitRun.START) {
            RunLevel = WeakReference(Minecraft.getInstance().level);
            Run = Dungeon.GetFloor()?.let {
                Floor: String -> SplitRun(Floor, Now);
            };
            return;
        }
        val Active: SplitRun = Run ?: return;
        val Ended: Int = Active.Hear(Text, Now) ?: return;
        CheckPart(Active, Ended);
        if (Active.IsDone()) Finish(Active);
    }

    private fun CheckPart(Active: SplitRun, Index: Int) {
        val Time: Long = Active.Duration(Index) ?: return;
        val Best: Long? = Records.BestPart(Active.Floor, Index, Active.Parts.size);
        if (Best != null && Time >= Best) return;
        Records.SavePart(Active.Floor, Index, Active.Parts.size, Time);
        if (Best != null && Announce.Value) Celebrate("New best!", Active.Parts[Index].Name + " in ", Time);
    }

    private fun Finish(Active: SplitRun) {
        val Times: List<Long> = Active.Times.filterNotNull();
        if (SendParty.Value) ChatTarget.Send(ChatTarget.Setting(), Summary(Active));
        if (Times.size < Active.Parts.size) return;
        val Best: Long? = Records.BestRun(Active.Floor, Times.size)?.last();
        if (Best != null && Times.last() >= Best) return;
        Records.SaveRun(Active.Floor, Times);
        if (Best != null && Announce.Value) Celebrate("New best run!", Active.Floor + " in ", Times.last());
    }

    private fun Celebrate(Title: String, Subject: String, Time: Long) {
        ChatUtil.Send(Component.literal(Title).withColor(BEST_COLOR)
            .append(Component.literal(" " + Subject).withColor(ThemeUtil.FOREGROUND))
            .append(Component.literal(NumberUtil.Stopwatch(Time)).withColor(ThemeUtil.LATEST)));
    }

    private fun Summary(Active: SplitRun): String {
        return Active.Floor + " in " + NumberUtil.Stopwatch(Active.Times.last() ?: 0L) + ": " + Active.Parts.indices.joinToString(", ") {
            Index: Int -> Active.Parts[Index].Name + " " + (Active.Duration(Index)?.let(NumberUtil::Stopwatch) ?: MISSING);
        };
    }

    private fun Describe(Shown: SplitRun, Now: Long, Best: List<Long>?, Current: Int = Shown.Current): List<PanelLine> {
        val Lines: MutableList<PanelLine> = mutableListOf(PanelLine(Title(Shown.Floor), NumberUtil.Stopwatch(Now), ThemeUtil.MUTED_FOREGROUND));
        val Wanted: List<Long>? = if (Compare.Value) Best else null;
        Shown.Parts.forEachIndexed {
            Index: Int, Part: SplitRun.Part ->
            when {
                Index < Current -> Lines.add(Passed(Part.Name, Shown.Times[Index], Wanted?.get(Index), Index == 0));
                Index == Current -> Lines.add(PanelLine(Part.Name, NumberUtil.Stopwatch(Now), NOW_COLOR, NOW_COLOR, Blank(Wanted), Marked = true, Ruled = Index == 0));
                Upcoming.Value -> Lines.add(PanelLine(Part.Name, Best?.get(Index)?.let(NumberUtil::Stopwatch) ?: MISSING, WAITING_COLOR, WAITING_COLOR, Blank(Wanted)));
            }
        };
        if (Wanted != null) Lines.add(PanelLine("Best Run", NumberUtil.Stopwatch(Wanted.last()), ThemeUtil.MUTED_FOREGROUND, BEST_COLOR, Ruled = true));
        return Lines;
    }

    private fun Passed(Name: String, Time: Long?, Best: Long?, First: Boolean): PanelLine {
        if (Best == null) return PanelLine(Name, Time?.let(NumberUtil::Stopwatch) ?: MISSING, Ruled = First);
        if (Time == null) return PanelLine(Name, MISSING, Extra = "", Ruled = First);
        val Behind: Double = (Time - Best) / SECOND_MILLIS;
        return PanelLine(Name, NumberUtil.Stopwatch(Time), Extra = (if (Behind > 0.0) "+" else "") + NumberUtil.Decimal(Behind, 1), ExtraColor = if (Behind > 0.0) ThemeUtil.OUTDATED else ThemeUtil.LATEST, Ruled = First);
    }

    private fun Blank(Wanted: List<Long>?): String? {
        return if (Wanted == null) null else "";
    }

    private fun Title(Floor: String): String {
        if (Floor == ENTRANCE) return "Entrance";
        return (if (Floor.startsWith('M')) "Master " else "Floor ") + Floor.last();
    }
}
