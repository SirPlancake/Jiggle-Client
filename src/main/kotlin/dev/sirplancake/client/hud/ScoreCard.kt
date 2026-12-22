package dev.sirplancake.client.hud;

import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

object ScoreCard {
    private const val PERCENT: Float = 100.0f;
    private const val REFRESH_MILLIS: Long = 250L;
    private const val MAX_CRYPTS: Int = 5;
    private const val LINE_GAP: Int = 1;
    private const val SEPARATOR: String = " | ";
    private const val GRAY: Int = 0xFFAAAAAA.toInt();
    private const val DARK_GRAY: Int = 0xFF555555.toInt();
    private const val PINK: Int = 0xFFFF55FF.toInt();
    private const val GREEN: Int = 0xFF55FF55.toInt();
    private const val RED: Int = 0xFFFF5555.toInt();
    private const val YES: String = "✔";
    private const val NO: String = "✖";
    private val GRADES: List<Pair<Int, String>> = listOf(300 to "S+", 270 to "S", 230 to "A", 160 to "B", 100 to "C");

    private class Part(val Label: String, val Value: String, val Color: Int);

    private class Stats(val Score: Int, val Found: Int, val Total: Int, val Crypts: Int, val Deaths: Int, val Mimic: Boolean?, val Prince: Boolean);

    private var Rows: List<List<Part>> = listOf();
    private var CheckedAt: Long = 0L;

    fun Height(Space: Int, Live: Boolean): Int {
        val Shown: List<List<Part>> = if (Live) Rows else Sample();
        return ((maxOf(Shown.size, 1) * LineStep() - LINE_GAP) * FitScale(Shown, Space)).roundToInt();
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Space: Int, Live: Boolean) {
        if (Live) Refresh();
        val Shown: List<List<Part>> = if (Live) Rows else Sample();
        val Text: Font = Minecraft.getInstance().font;
        val Scale: Float = FitScale(Shown, Space);
        val Inner: Int = (Space / Scale).roundToInt();
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Left.toFloat(), Top.toFloat());
        Graphics.pose().scale(Scale, Scale);
        Shown.forEachIndexed {
            Index: Int, Row: List<Part> -> DrawRow(Graphics, Text, Row, (Inner - Width(Text, Row)) / 2, Index * LineStep());
        };
        Graphics.pose().popMatrix();
    }

    private fun FitScale(Shown: List<List<Part>>, Space: Int): Float {
        val Text: Font = Minecraft.getInstance().font;
        val Widest: Int = Shown.maxOfOrNull {
            Row: List<Part> -> Width(Text, Row);
        } ?: 1;
        return minOf(RenderUtil.TextScale() * DungeonMapHUD.Size / PERCENT, Space.toFloat() / maxOf(1, Widest));
    }

    private fun LineStep(): Int {
        return Minecraft.getInstance().font.lineHeight + LINE_GAP;
    }

    private fun DrawRow(Graphics: GuiGraphicsExtractor, Text: Font, Row: List<Part>, Start: Int, Y: Int) {
        var X: Int = Start;
        Row.forEachIndexed {
            Index: Int, Entry: Part ->
            if (Index > 0) {
                Graphics.text(Text, SEPARATOR, X, Y, DARK_GRAY, true);
                X += Text.width(SEPARATOR);
            }
            Graphics.text(Text, Entry.Label, X, Y, GRAY, true);
            X += Text.width(Entry.Label);
            Graphics.text(Text, Entry.Value, X, Y, Entry.Color, true);
            X += Text.width(Entry.Value);
        };
    }

    private fun Width(Text: Font, Row: List<Part>): Int {
        val Parts: Int = Row.sumOf {
            Entry: Part -> Text.width(Entry.Label) + Text.width(Entry.Value);
        };
        return Parts + Text.width(SEPARATOR) * maxOf(Row.size - 1, 0);
    }

    private fun Refresh() {
        val Now: Long = System.currentTimeMillis();
        if (Now - CheckedAt < REFRESH_MILLIS) return;
        CheckedAt = Now;
        Rows = Build(Stats(
            Dungeon.GetScore(),
            DungeonScore.SecretsFound(),
            DungeonScore.SecretsTotal(),
            DungeonScore.Crypts(),
            DungeonScore.TotalDeaths(),
            if (DungeonScore.HasMimic()) DungeonScore.MimicDead else null,
            DungeonScore.PrinceDead
        ));
    }

    private fun Sample(): List<List<Part>> {
        return Build(Stats(300, 50, 60, 5, 0, true, false));
    }

    private fun Build(Run: Stats): List<List<Part>> {
        val Top: MutableList<Part> = mutableListOf();
        val Bottom: MutableList<Part> = mutableListOf();
        Top.add(Part("Score: ", Run.Score.toString() + " (" + Grade(Run.Score) + ")", PINK));
        Top.add(Part("Secrets: ", Run.Found.toString() + "/" + Run.Total, PINK));
        Bottom.add(Part("Crypts: ", Run.Crypts.toString(), if (Run.Crypts >= MAX_CRYPTS) GREEN else PINK));
        Bottom.add(Part("Deaths: ", Run.Deaths.toString(), if (Run.Deaths == 0) GREEN else RED));
        if (Run.Mimic != null) Bottom.add(Check("Mimic: ", Run.Mimic));
        Bottom.add(Check("Prince: ", Run.Prince));
        return listOf(Top, Bottom);
    }

    private fun Check(Label: String, Done: Boolean): Part {
        return Part(Label, if (Done) YES else NO, if (Done) GREEN else RED);
    }

    private fun Grade(Score: Int): String {
        return GRADES.firstOrNull {
            (Needed: Int, _: String) -> Score >= Needed;
        }?.second ?: "D";
    }
}
