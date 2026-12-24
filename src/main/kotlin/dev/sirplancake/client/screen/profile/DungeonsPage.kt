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

object DungeonsPage {
    private const val LEVEL_HEIGHT: Int = 62;
    private const val LEVEL_WIDTH: Int = 340;
    private const val STAT_NAME: Int = 21;
    private const val STAT_VALUE: Int = 42;
    private const val TABLES: Int = 2;
    private const val TABLE_EDGE: Int = 8;
    private const val ROW_HEIGHT: Int = 30;
    private const val NAME_WIDTH: Int = 106;
    private const val NONE: String = "-";
    private val COLUMNS: List<String> = listOf("Runs", "Score", "Fastest", "S", "S+");

    fun Draw(Painter: ProfilePainter, Profile: SkyBlockProfile): Int {
        if (Profile.Hidden) {
            Painter.Hidden(0, 0, Painter.Width, Painter.Height);
            return Painter.Height + GAP;
        }
        val Stats: DungeonStats = Profile.Dungeons;
        DrawLevel(Painter, Stats);
        val Below: Int = Painter.Grid(Stats.Classes, Stats.Classes.size, LEVEL_HEIGHT, LEVEL_HEIGHT + GAP) {
            Class: ClassStat, X: Int, Y: Int, Width: Int ->
            Painter.Card(X, Y, Width, LEVEL_HEIGHT, if (Class.Selected) ThemeUtil.RING else ThemeUtil.BORDER);
            Painter.Compact(Class.Name, ProfileIcons.Of(Class.ID), Class.Experience, Class.Progress, X + PADDING, Y, Width - PADDING * 2, LEVEL_HEIGHT);
        };
        val Height: Int = ROW_HEIGHT * (Stats.Floors.size + 1) + TABLE_EDGE * 2;
        return Painter.Grid(listOf("Catacombs" to Stats.Floors, "Master Mode" to Stats.MasterFloors), TABLES, Height, Below) {
            (Name: String, Floors: List<FloorStat>), X: Int, Y: Int, Width: Int ->
            Painter.Card(X, Y, Width, Height);
            DrawTable(Painter, Name, Floors, X + PADDING, Y + TABLE_EDGE, Width - PADDING * 2);
        };
    }

    private fun DrawLevel(Painter: ProfilePainter, Stats: DungeonStats) {
        val Left: Int = PADDING + LEVEL_WIDTH + PADDING * 2;
        val Shown: List<Pair<String, String>> = listOf(
            "Class Average" to NumberUtil.Decimal(Stats.ClassAverage, 2),
            "Runs" to NumberUtil.Whole(Stats.Runs.toDouble()),
            "Secrets" to NumberUtil.Whole(Stats.Secrets.toDouble()),
            "Secrets Per Run" to NumberUtil.Decimal(Stats.SecretsPerRun, 2)
        );
        Painter.Card(0, 0, Painter.Width, LEVEL_HEIGHT);
        Painter.Compact("Catacombs", ProfileIcons.Of("catacombs"), Stats.Experience, Stats.Progress, PADDING, 0, LEVEL_WIDTH, LEVEL_HEIGHT);
        Shown.forEachIndexed {
            Index: Int, Stat: Pair<String, String> ->
            val X: Int = Left + (Painter.Width - Left) * Index / Shown.size;
            Painter.Text(Stat.first, X, STAT_NAME, ThemeUtil.MUTED_FOREGROUND, SMALL);
            Painter.Text(Stat.second, X, STAT_VALUE);
        };
    }

    private fun DrawTable(Painter: ProfilePainter, Name: String, Floors: List<FloorStat>, X: Int, Y: Int, Width: Int) {
        DrawRow(Painter, Name, COLUMNS, X, Y, Width, SMALL);
        Floors.forEachIndexed {
            Index: Int, Floor: FloorStat -> DrawRow(Painter, Floor.Name, Cells(Floor), X, Y + ROW_HEIGHT * (Index + 1), Width, 1.0f);
        };
    }

    private fun DrawRow(Painter: ProfilePainter, Name: String, Cells: List<String>, X: Int, Y: Int, Width: Int, Size: Float) {
        val CenterY: Int = Y + ROW_HEIGHT / 2;
        Painter.Text(Name, X, CenterY);
        Cells.forEachIndexed {
            Index: Int, Cell: String -> Painter.TextRight(Cell, X + NAME_WIDTH + (Width - NAME_WIDTH) * (Index + 1) / Cells.size, CenterY, if (Cells === COLUMNS || Cell == NONE) ThemeUtil.MUTED_FOREGROUND else ThemeUtil.FOREGROUND, Size);
        };
    }

    private fun Cells(Floor: FloorStat): List<String> {
        return listOf(Whole(Floor.Runs), Whole(Floor.BestScore)) + listOf(Floor.Fastest, Floor.FastestS, Floor.FastestSPlus).map {
            Time: Double -> if (Time <= 0.0) NONE else NumberUtil.Clock(Time);
        };
    }

    private fun Whole(Count: Int): String {
        return if (Count <= 0) NONE else NumberUtil.Whole(Count.toDouble());
    }
}