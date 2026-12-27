package dev.sirplancake.client.hud;

import dev.sirplancake.client.screen.Box;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

abstract class PanelHUD(override val ID: String, override val Label: String, private val Across: Int, private val Down: Int, override var Size: Int, private val StartX: Double = EDGE_X) : HUDElement {
    companion object {
        const val BESIDE_MAP: Int = 317;
        const val UNDER_SPLITS: Int = 206;
        const val MAP_WIDTH: Int = 299;
        const val MAP_HEIGHT: Int = 346;
        const val MARGIN: Int = 16;
        private const val EDGE_X: Double = 0.0099;
        private const val EDGE_Y: Double = 0.0188;
        private const val NARROWEST: Int = 230;
        private const val PERCENT: Float = 100.0f;
        private const val OPACITY: Float = 0.9f;
        private const val TEXT_SCALE: Float = 0.8f;
        private const val PADDING: Int = 12;
        private const val RADIUS: Int = 9;
        private const val GAP: Int = 8;
        private const val COLUMN_GAP: Int = 10;
        private const val BAR_GAP: Int = 6;
        private const val BAR_HEIGHT: Int = 4;
        private const val ICON_SIZE: Int = 22;
        private const val MARK_X: Int = 6;
        private const val MARK_Y: Int = 5;
        private const val MARK_RADIUS: Int = 4;
        private const val SEPARATOR: Int = 0xFF36363B.toInt();
    }

    override var X: Double = StartX;
    override var Y: Double = EDGE_Y;

    abstract fun Lines(): List<PanelLine>;

    protected abstract fun Sample(): List<PanelLine>;

    fun Untouched(): Boolean {
        return X == StartX && Y == EDGE_Y;
    }

    fun Home(): Box {
        val Bounds: IntArray = Bounds();
        if (!Untouched()) return Box(super.Left(), super.Top(), Bounds[0], Bounds[1]);
        val Scale: Float = RenderUtil.TextScale() / 2.0f;
        val Edge: Int = RenderUtil.ScalePixels(MARGIN);
        val Start: Int = if (StartX == EDGE_X) Edge else Minecraft.getInstance().window.width - Bounds[0] - Edge;
        return Box(Start + (Across * Scale).roundToInt(), Edge + (Down * Scale).roundToInt(), Bounds[0], Bounds[1]);
    }

    override fun Left(): Int {
        return PanelPush.Spot(this).Left;
    }

    override fun Top(): Int {
        return PanelPush.Spot(this).Top;
    }

    override fun Bounds(): IntArray {
        val Shown: List<PanelLine> = Shown();
        val Rules: Int = Shown.count(PanelLine::Ruled) * (Scaled(GAP) + Scaled(1));
        return intArrayOf(maxOf(Scaled(NARROWEST), Shown.maxOf(::LineWidth)) + Scaled(PADDING) * 2, Shown.sumOf(::LineHeight) + (Shown.size - 1) * Scaled(GAP) + Rules + Scaled(PADDING) * 2);
    }

    override fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        val Bounds: IntArray = Bounds();
        val Shown: List<PanelLine> = Shown();
        val Extras: Int = Shown.maxOf(::ExtraWidth);
        val Start: Int = Left + Scaled(PADDING);
        val End: Int = Left + Bounds[0] - Scaled(PADDING);
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Bounds[0], Top + Bounds[1], Scaled(RADIUS), RenderUtil.WithAlpha(ThemeUtil.BORDER, OPACITY), RenderUtil.WithAlpha(ThemeUtil.CARD, OPACITY));
        var LineTop: Int = Top + Scaled(PADDING);
        for (Line: PanelLine in Shown) {
            if (Line.Ruled) {
                Graphics.fill(Start, LineTop, End, LineTop + Scaled(1), SEPARATOR);
                LineTop += Scaled(1) + Scaled(GAP);
            }
            DrawLine(Graphics, Line, Start, LineTop, End, Extras);
            LineTop += LineHeight(Line) + Scaled(GAP);
        }
    }

    private fun DrawLine(Graphics: GuiGraphicsExtractor, Line: PanelLine, Start: Int, Top: Int, End: Int, Extras: Int) {
        val Tall: Int = LineHeight(Line);
        val Bar: Int = if (Line.Bar == null) 0 else Scaled(BAR_GAP) + Scaled(BAR_HEIGHT);
        val TextTop: Int = Top + (Tall - TextHeight() - Bar) / 2;
        val TextStart: Int = Start + IconSpace(Line);
        if (Line.Marked) RenderUtil.RoundedFill(Graphics, Start - Scaled(MARK_X), Top - Scaled(MARK_Y), End + Scaled(MARK_X), Top + Tall + Scaled(MARK_Y), Scaled(MARK_RADIUS), ThemeUtil.HOVER_SURFACE);
        if (Line.Icon != null) RenderUtil.Item(Graphics, Line.Icon, Start, Top + (Tall - Scaled(ICON_SIZE)) / 2, Scaled(ICON_SIZE), 1.0f);
        Write(Graphics, Line.Label, TextStart, TextTop, Line.Color);
        val ValueEnd: Int = if (Line.Extra == null) End else End - Extras - Scaled(COLUMN_GAP);
        Write(Graphics, Line.Value, ValueEnd - Width(Line.Value), TextTop, Line.ValueColor);
        if (Line.Extra != null) Write(Graphics, Line.Extra, End - Width(Line.Extra), TextTop, Line.ExtraColor);
        if (Line.Bar != null) DrawBar(Graphics, Line, TextStart, TextTop + TextHeight() + Scaled(BAR_GAP), End);
    }

    private fun DrawBar(Graphics: GuiGraphicsExtractor, Line: PanelLine, Start: Int, Top: Int, End: Int) {
        val Bottom: Int = Top + Scaled(BAR_HEIGHT);
        val Filled: Int = ((End - Start) * (Line.Bar ?: 0.0f).coerceIn(0.0f, 1.0f)).roundToInt();
        RenderUtil.RoundedFill(Graphics, Start, Top, End, Bottom, Scaled(BAR_HEIGHT) / 2, ThemeUtil.BORDER);
        if (Filled > 0) RenderUtil.RoundedFill(Graphics, Start, Top, Start + Filled, Bottom, Scaled(BAR_HEIGHT) / 2, Line.BarColor);
    }

    private fun Write(Graphics: GuiGraphicsExtractor, Text: String, Left: Int, Top: Int, Color: Int) {
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Left.toFloat(), Top.toFloat());
        Graphics.pose().scale(TextScale(), TextScale());
        Graphics.text(Minecraft.getInstance().font, Text, 0, 0, Color, true);
        Graphics.pose().popMatrix();
    }

    private fun Shown(): List<PanelLine> {
        return if (Visible()) Lines() else Sample();
    }

    private fun LineWidth(Line: PanelLine): Int {
        val Extra: Int = if (Line.Extra == null) 0 else ExtraWidth(Line) + Scaled(COLUMN_GAP);
        return IconSpace(Line) + Width(Line.Label) + Scaled(COLUMN_GAP) + Width(Line.Value) + Extra;
    }

    private fun LineHeight(Line: PanelLine): Int {
        val Text: Int = TextHeight() + if (Line.Bar == null) 0 else Scaled(BAR_GAP) + Scaled(BAR_HEIGHT);
        return if (Line.Icon == null) Text else maxOf(Text, Scaled(ICON_SIZE));
    }

    private fun IconSpace(Line: PanelLine): Int {
        return if (Line.Icon == null) 0 else Scaled(ICON_SIZE) + Scaled(COLUMN_GAP);
    }

    private fun ExtraWidth(Line: PanelLine): Int {
        return Width(Line.Extra ?: "");
    }

    private fun Width(Text: String): Int {
        return RenderUtil.TextWidth(Text, TextScale());
    }

    private fun TextHeight(): Int {
        return RenderUtil.TextHeight(TextScale());
    }

    private fun TextScale(): Float {
        return RenderUtil.TextScale() * TEXT_SCALE * Size / PERCENT;
    }

    private fun Scaled(Value: Int): Int {
        return maxOf(1, (Value * RenderUtil.TextScale() / 2.0f * Size / PERCENT).roundToInt());
    }
}
