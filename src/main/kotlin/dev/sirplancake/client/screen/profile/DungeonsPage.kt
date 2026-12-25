package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.ClassStat;
import dev.sirplancake.client.profile.DungeonStats;
import dev.sirplancake.client.profile.FloorStat;
import dev.sirplancake.client.profile.SkyBlockProfile;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.GAP;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.GOLD;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.PADDING;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.SMALL;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.world.item.ItemStack;

object DungeonsPage {
    private const val LEVEL_HEIGHT: Int = 78;
    private const val LEVEL_COLUMNS: Int = 2;
    private const val LEVEL_ICON: Int = 44;
    private const val LEVEL_NAME: Int = 20;
    private const val LEVEL_BAR: Int = 40;
    private const val LEVEL_DETAIL: Int = 59;
    private const val STAT_NAME: Int = 26;
    private const val STAT_VALUE: Int = 50;
    private const val STAT_SIZE: Float = 1.3f;
    private const val CLASS_HEIGHT: Int = 62;
    private const val FLOOR_COLUMNS: Int = 8;
    private const val FLOOR_HEIGHT: Int = 126;
    private const val FLOOR_ICON: Int = 48;
    private const val FLOOR_EDGE: Int = 12;
    private const val FLOOR_NAME: Int = 74;
    private const val FLOOR_BEST: Int = 94;
    private const val FLOOR_NOTE: Int = 112;
    private const val NONE: String = "-";
    private val BOSSES: List<String> = listOf("The Watcher", "Bonzo", "Scarf", "The Professor", "Thorn", "Livid", "Sadan", "Necron");

    fun Draw(Painter: ProfilePainter, Profile: SkyBlockProfile): Int {
        if (Profile.Hidden) {
            Painter.Hidden(0, 0, Painter.Width, Painter.Height);
            return Painter.Height + GAP;
        }
        val Stats: DungeonStats = Profile.Dungeons;
        DrawLevel(Painter, Stats);
        val Below: Int = Painter.Grid(Stats.Classes, Stats.Classes.size, CLASS_HEIGHT, LEVEL_HEIGHT + GAP) {
            Class: ClassStat, X: Int, Y: Int, Width: Int ->
            Painter.Card(X, Y, Width, CLASS_HEIGHT, if (Class.Selected) ThemeUtil.RING else ThemeUtil.BORDER);
            Painter.Compact(Class.Name, ProfileIcons.Of(Class.ID), Class.Experience, Class.Progress, X + PADDING, Y, Width - PADDING * 2, CLASS_HEIGHT);
        };
        val Height: Int = maxOf(FLOOR_HEIGHT, (Painter.Height - Below - GAP) / 2);
        return Painter.Grid(Stats.Floors + null + Stats.MasterFloors, FLOOR_COLUMNS, Height, Below) {
            Floor: FloorStat?, X: Int, Y: Int, Width: Int ->
            Painter.Card(X, Y, Width, Height);
            if (Floor == null) DrawTotal(Painter, Stats, X, Y, Width, Height) else DrawFloor(Painter, Floor, X, Y, Width, Height);
        };
    }

    private fun DrawLevel(Painter: ProfilePainter, Stats: DungeonStats) {
        val Column: (Int) -> Int = {
            Index: Int -> (Painter.Width + GAP) * Index / Stats.Classes.size;
        };
        val Left: Int = PADDING * 2 + LEVEL_ICON;
        val Right: Int = Column(LEVEL_COLUMNS) - GAP - PADDING;
        Painter.Card(0, 0, Right + PADDING, LEVEL_HEIGHT);
        Painter.Item(ProfileIcons.Of("catacombs"), PADDING, (LEVEL_HEIGHT - LEVEL_ICON) / 2, LEVEL_ICON);
        Painter.Text("Catacombs", Left, LEVEL_NAME);
        Painter.LevelText(Stats.Progress.Level.toString(), Right, LEVEL_NAME, Stats.Progress);
        Painter.Bar(Left, LEVEL_BAR, Right - Left, Stats.Progress);
        Painter.Text(Painter.Detail(Stats.Experience, Stats.Progress), Left, LEVEL_DETAIL, ThemeUtil.MUTED_FOREGROUND, SMALL);
        listOf(
            "Class Average" to NumberUtil.Decimal(Stats.ClassAverage, 2),
            "Secrets" to NumberUtil.Whole(Stats.Secrets.toDouble()),
            "Secrets Per Run" to NumberUtil.Decimal(Stats.SecretsPerRun, 2)
        ).forEachIndexed {
            Index: Int, Stat: Pair<String, String> ->
            val X: Int = Column(LEVEL_COLUMNS + Index);
            val Width: Int = Column(LEVEL_COLUMNS + Index + 1) - GAP - X;
            Painter.Card(X, 0, Width, LEVEL_HEIGHT);
            Painter.TextMiddle(Stat.first, X + Width / 2, STAT_NAME, ThemeUtil.MUTED_FOREGROUND, SMALL);
            Painter.TextMiddle(Stat.second, X + Width / 2, STAT_VALUE, Size = STAT_SIZE);
        };
    }

    private fun DrawFloor(Painter: ProfilePainter, Floor: FloorStat, X: Int, Y: Int, Width: Int, Height: Int) {
        val Boss: String = BOSSES[Floor.Name.last().digitToIntOrNull() ?: 0];
        val Metal: String = if (Floor.Name.startsWith('M')) "DIAMOND_" else "GOLD_";
        val Icon: ItemStack = if (Boss == BOSSES.first()) ProfileIcons.Of("catacombs") else ProfileIcons.Head(Metal + Boss.substringAfterLast(' ').uppercase() + "_HEAD");
        val Best: String = if (Floor.FastestSPlus > 0.0) "S+ " + Time(Floor.FastestSPlus) else if (Floor.FastestS > 0.0) "S " + Time(Floor.FastestS) else Time(Floor.Fastest);
        val Color: Int = if (Floor.FastestSPlus > 0.0) GOLD else if (Best == NONE) ThemeUtil.MUTED_FOREGROUND else ThemeUtil.FOREGROUND;
        DrawCard(Painter, Icon, listOf(Floor.Name, Best, if (Floor.Runs > 0) Whole(Floor.Runs) + " runs" else "No runs"), Color, X, Y, Width, Height);
        Painter.Explain(X, Y, Width, Height) {
            listOf("§a" + Boss, "", Row("Runs", Whole(Floor.Runs)), Row("Best Score", Whole(Floor.BestScore)), Row("Fastest", Time(Floor.Fastest)), Row("Fastest S", Time(Floor.FastestS)), Row("Fastest S+", Time(Floor.FastestSPlus)));
        };
    }

    private fun DrawTotal(Painter: ProfilePainter, Stats: DungeonStats, X: Int, Y: Int, Width: Int, Height: Int) {
        val Master: Int = Stats.MasterFloors.sumOf(FloorStat::Runs);
        DrawCard(Painter, ProfileIcons.Of("Total"), listOf("Total", Whole(Stats.Runs), "runs"), ThemeUtil.FOREGROUND, X, Y, Width, Height);
        Painter.Explain(X, Y, Width, Height) {
            listOf("§aAll Runs", "", Row("Catacombs", Whole(Stats.Runs - Master)), Row("Master Mode", Whole(Master)));
        };
    }

    private fun DrawCard(Painter: ProfilePainter, Icon: ItemStack, Lines: List<String>, Color: Int, X: Int, Y: Int, Width: Int, Height: Int) {
        val Top: Int = Y + (Height - FLOOR_HEIGHT) / 2;
        val Middle: Int = X + Width / 2;
        Painter.Item(Icon, Middle - FLOOR_ICON / 2, Top + FLOOR_EDGE, FLOOR_ICON);
        Painter.TextMiddle(Lines[0], Middle, Top + FLOOR_NAME);
        Painter.TextMiddle(Lines[1], Middle, Top + FLOOR_BEST, Color);
        Painter.TextMiddle(Lines[2], Middle, Top + FLOOR_NOTE, ThemeUtil.MUTED_FOREGROUND, SMALL);
    }

    private fun Row(Name: String, Value: String): String {
        return "§7" + Name + ": §f" + Value;
    }

    private fun Time(Milliseconds: Double): String {
        return if (Milliseconds <= 0.0) NONE else NumberUtil.Clock(Milliseconds);
    }

    private fun Whole(Count: Int): String {
        return NumberUtil.Whole(Count.toDouble());
    }
}