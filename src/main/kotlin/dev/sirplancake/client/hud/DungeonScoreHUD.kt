package dev.sirplancake.client.hud;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.module.dungeons.misc.DungeonScoreModule;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

object DungeonScoreHUD : HUDElement {
    private const val PERCENT: Float = 100.0f;
    private const val REFRESH_MILLIS: Long = 250L;
    private const val MAX_CRYPTS: Int = 5;
    private const val LINE_GAP: Int = 1;
    private const val RADIUS: Int = 18;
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

    override val ID: String = "dungeon_score";
    override val Label: String = "Dungeon Display";
    override var X: Double = 0.01;
    override var Y: Double = 0.3;
    override var Size: Int = 100;

    private var Rows: List<List<Part>> = listOf();
    private var CheckedAt: Long = 0L;

    override fun Visible(): Boolean {
        return DungeonScoreModule.Enabled && Dungeon.IsDungeon();
    }

    override fun Bounds(): IntArray {
        val Shown: List<List<Part>> = if (Visible()) Rows else Sample();
        val Text: Font = Minecraft.getInstance().font;
        val Widest: Int = Shown.maxOfOrNull {
            Row: List<Part> -> Width(Text, Row);
        } ?: Text.width(Label);
        val Count: Int = maxOf(Shown.size, 1);
        val Edge: Int = Pad() * 2;
        return intArrayOf((Widest * Scale()).roundToInt() + Edge, ((Count * (Text.lineHeight + LINE_GAP) - LINE_GAP) * Scale()).roundToInt() + Edge);
    }

    override fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        Refresh();
        DrawRows(Graphics, Left, Top, Rows);
    }

    override fun Preview(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        DrawRows(Graphics, Left, Top, Sample());
    }

    private fun DrawRows(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Shown: List<List<Part>>) {
        val Text: Font = Minecraft.getInstance().font;
        val Widest: Int = Shown.maxOfOrNull {
            Row: List<Part> -> Width(Text, Row);
        } ?: 0;
        DrawPanel(Graphics, Left, Top);
        Graphics.pose().pushMatrix();
        Graphics.pose().translate((Left + Pad()).toFloat(), (Top + Pad()).toFloat());
        Graphics.pose().scale(Scale(), Scale());
        Shown.forEachIndexed {
            Index: Int, Row: List<Part> -> DrawRow(Graphics, Text, Row, (Widest - Width(Text, Row)) / 2, Index * (Text.lineHeight + LINE_GAP));
        };
        Graphics.pose().popMatrix();
    }

    private fun DrawPanel(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        if (!DungeonScoreModule.Background.Value) return;
        val Fill: Int = RenderUtil.WithAlpha(ThemeUtil.CARD, DungeonScoreModule.Opacity.Value / PERCENT);
        val Edge: Int = if (DungeonScoreModule.Border.Value) RenderUtil.WithAlpha(ThemeUtil.BORDER, DungeonScoreModule.Opacity.Value / PERCENT) else Fill;
        val Bounds: IntArray = Bounds();
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Bounds[0], Top + Bounds[1], (RenderUtil.ScalePixels(RADIUS) * Size / PERCENT).roundToInt(), Edge, Fill);
    }

    private fun Pad(): Int {
        return (RenderUtil.ScalePixels(DungeonScoreModule.Padding.Value) * Size / PERCENT).roundToInt();
    }

    private fun DrawRow(Graphics: GuiGraphicsExtractor, Text: Font, Row: List<Part>, Start: Int, Y: Int) {
        val Shadow: Boolean = DungeonScoreModule.Shadow.Value;
        var X: Int = Start;
        Row.forEachIndexed {
            Index: Int, Entry: Part ->
            if (Index > 0) {
                Graphics.text(Text, SEPARATOR, X, Y, DARK_GRAY, Shadow);
                X += Text.width(SEPARATOR);
            }
            Graphics.text(Text, Entry.Label, X, Y, GRAY, Shadow);
            X += Text.width(Entry.Label);
            Graphics.text(Text, Entry.Value, X, Y, Entry.Color, Shadow);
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
        AddIf(Top, DungeonScoreModule.ShowScore, Part("Score: ", Run.Score.toString() + " (" + Grade(Run.Score) + ")", PINK));
        AddIf(Top, DungeonScoreModule.ShowSecrets, Part("Secrets: ", Run.Found.toString() + "/" + Run.Total, PINK));
        AddIf(Bottom, DungeonScoreModule.ShowCrypts, Part("Crypts: ", Run.Crypts.toString(), if (Run.Crypts >= MAX_CRYPTS) GREEN else PINK));
        AddIf(Bottom, DungeonScoreModule.ShowDeaths, Part("Deaths: ", Run.Deaths.toString(), if (Run.Deaths == 0) GREEN else RED));
        if (Run.Mimic != null) AddIf(Bottom, DungeonScoreModule.ShowMimic, Check("Mimic: ", Run.Mimic));
        AddIf(Bottom, DungeonScoreModule.ShowPrince, Check("Prince: ", Run.Prince));
        return listOf(Top, Bottom).filter {
            Row: List<Part> -> Row.isNotEmpty();
        };
    }

    private fun AddIf(Row: MutableList<Part>, Shown: BooleanSetting, Entry: Part) {
        if (Shown.Value) Row.add(Entry);
    }

    private fun Check(Label: String, Done: Boolean): Part {
        return Part(Label, if (Done) YES else NO, if (Done) GREEN else RED);
    }

    private fun Grade(Score: Int): String {
        return GRADES.firstOrNull {
            (Needed: Int, _: String) -> Score >= Needed;
        }?.second ?: "D";
    }

    private fun Scale(): Float {
        return RenderUtil.TextScale() * Size / PERCENT;
    }
}
