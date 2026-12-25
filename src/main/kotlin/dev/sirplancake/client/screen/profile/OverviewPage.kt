package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.LevelProgress;
import dev.sirplancake.client.profile.Networth;
import dev.sirplancake.client.profile.SkillStat;
import dev.sirplancake.client.profile.SkyBlockProfile;
import dev.sirplancake.client.profile.SlayerStat;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.GAP;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.GOLD;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.HIDDEN;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.PADDING;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.ThemeUtil;

object OverviewPage {
    private class Row(val ID: String, val Name: String, val Experience: Double, val Progress: LevelProgress);

    private const val PANEL_WIDTH: Int = 250;
    private const val SMALLEST_HEIGHT: Int = 440;
    private const val NAME: Int = 22;
    private const val FIGURE_TOP: Int = 38;
    private const val STATS_HEIGHT: Int = 182;
    private const val FIRST_STAT: Int = 18;
    private const val STAT_HEIGHT: Int = 24;
    private const val COLUMNS: Int = 2;
    private const val COLUMN_GAP: Int = 24;
    private const val CARD_EDGE: Int = 10;
    private const val SKILL_LINES: Int = 6;
    private const val SLAYER_LINES: Int = 3;

    fun Draw(Painter: ProfilePainter, Profile: SkyBlockProfile): Int {
        val Height: Int = maxOf(Painter.Height, SMALLEST_HEIGHT);
        DrawPlayer(Painter, Profile, Height);
        val Skills: List<Row> = Profile.Skills.map {
            Skill: SkillStat -> Row(Skill.ID, Skill.Name, Skill.Experience, Skill.Progress);
        };
        val Slayers: List<Row> = if (Profile.Hidden) listOf() else Profile.Slayers.map {
            Slayer: SlayerStat -> Row(Slayer.ID, Slayer.Name.substringBefore(' '), Slayer.Experience, Slayer.Progress);
        };
        val SkillLines: Int = if (Skills.isEmpty()) SKILL_LINES else Lines(Skills);
        val SlayerLines: Int = if (Slayers.isEmpty()) SLAYER_LINES else Lines(Slayers);
        val Split: Int = (Height - GAP - CARD_EDGE * 4) * SkillLines / (SkillLines + SlayerLines) + CARD_EDGE * 2;
        DrawRows(Painter, Skills, 0, Split);
        DrawRows(Painter, Slayers, Split + GAP, Height - Split - GAP);
        return Height + GAP;
    }

    private fun DrawPlayer(Painter: ProfilePainter, Profile: SkyBlockProfile, Height: Int) {
        val StatsTop: Int = Height - STATS_HEIGHT;
        val Title: String = Painter.PlayerTitle(if (Profile.Hidden) null else Profile.Level.Level);
        val TitleSize: Float = minOf(1.0f, (PANEL_WIDTH - PADDING * 2).toFloat() / Painter.TextWidth(Title));
        val Right: Int = PANEL_WIDTH - PADDING;
        Painter.Card(0, 0, PANEL_WIDTH, Height);
        Painter.Text(Title, (PANEL_WIDTH - Painter.TextWidth(Title, TitleSize)) / 2, NAME, ThemeUtil.FOREGROUND, TitleSize);
        Painter.Figure(PADDING, FIGURE_TOP, PANEL_WIDTH - PADDING * 2, StatsTop - FIGURE_TOP, Profile.Worth?.Worn ?: listOf());
        Stats(Profile).forEachIndexed {
            Index: Int, Stat: Triple<String, String, Int> ->
            Painter.Text(Stat.first, PADDING, StatsTop + FIRST_STAT + STAT_HEIGHT * Index, ThemeUtil.MUTED_FOREGROUND);
            Painter.TextRight(Stat.second, Right, StatsTop + FIRST_STAT + STAT_HEIGHT * Index, if (Stat.second == HIDDEN) ThemeUtil.MUTED_FOREGROUND else Stat.third);
        };
    }

    private fun Stats(Profile: SkyBlockProfile): List<Triple<String, String, Int>> {
        val Average: Double? = Profile.SkillAverage;
        return listOf(
            Triple("Networth", Worth(Profile), GOLD),
            Triple("Purse", Coins(Profile.Purse), GOLD),
            Triple("Bank", Coins(Profile.Bank), GOLD),
            Triple("Skill Average", if (Average == null) HIDDEN else NumberUtil.Decimal(Average, 2), ThemeUtil.FOREGROUND),
            Triple("Catacombs", if (Profile.Hidden) HIDDEN else NumberUtil.Decimal(Profile.Dungeons.Progress.Exact(), 2), ThemeUtil.FOREGROUND),
            Triple("Fairy Souls", if (Profile.Hidden) HIDDEN else Profile.FairySouls.toString(), ThemeUtil.FOREGROUND),
            Triple("Deaths", if (Profile.Hidden) HIDDEN else NumberUtil.Short(Profile.Deaths.toDouble()), ThemeUtil.FOREGROUND)
        );
    }

    private fun DrawRows(Painter: ProfilePainter, Rows: List<Row>, Y: Int, Height: Int) {
        val Left: Int = PANEL_WIDTH + GAP;
        val Width: Int = Painter.Width - Left;
        if (Rows.isEmpty()) {
            Painter.Hidden(Left, Y, Width, Height);
            return;
        }
        val Space: Int = Height - CARD_EDGE * 2;
        val Count: Int = Lines(Rows);
        val Cell: Int = (Width - PADDING * 2 - COLUMN_GAP) / COLUMNS;
        Painter.Card(Left, Y, Width, Height);
        Rows.forEachIndexed {
            Index: Int, Entry: Row ->
            val X: Int = Left + PADDING + (Cell + COLUMN_GAP) * (Index % COLUMNS);
            val Line: Int = Index / COLUMNS;
            Painter.Compact(Entry.Name, ProfileIcons.Of(Entry.ID), Entry.Experience, Entry.Progress, X, Y + CARD_EDGE + Space * Line / Count, Cell, Space / Count);
        };
    }

    private fun Lines(Rows: List<Row>): Int {
        return maxOf(1, (Rows.size + COLUMNS - 1) / COLUMNS);
    }

    private fun Coins(Amount: Double?): String {
        return if (Amount == null) HIDDEN else NumberUtil.Short(Amount);
    }

    private fun Worth(Profile: SkyBlockProfile): String {
        val Result: Networth? = Profile.Worth;
        if (Result != null) return if (Result.Hidden) HIDDEN else NumberUtil.Short(Result.Total);
        return if (Profile.WorthProblem == null) "Loading..." else "Unavailable";
    }
}
