package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

class SegmentedWidget(private val Options: List<String>, private var Value: String) : BaseWidget() {
    companion object {
        const val HEIGHT: Int = 36;
        private const val RADIUS: Int = 6;
        private const val INSET: Int = 3;
        private const val SEGMENT_PADDING: Int = 20;
        private const val SLIDE_RATE: Float = 18.0f;
    }

    private var Shown: Float = Options.indexOf(Value).toFloat();
    private var LastFrame: Long = System.nanoTime();

    fun Selected(): Int {
        return Options.indexOf(Value);
    }

    fun FittingWidth(): Int {
        val Widest: Int = Options.maxOf {
            Option: String -> RenderUtil.TextWidth(Option, RenderUtil.TextScale());
        };
        return (Widest + RenderUtil.ScalePixels(SEGMENT_PADDING) * 2) * Options.size + RenderUtil.ScalePixels(INSET) * 2;
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Shown = AnimationUtil.Approach(Shown, Options.indexOf(Value).toFloat(), SLIDE_RATE, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
        val Scale: Float = RenderUtil.TextScale();
        val Inset: Int = RenderUtil.ScalePixels(INSET);
        val Radius: Int = RenderUtil.ScalePixels(RADIUS);
        val CardLeft: Int = (X + Inset + SegmentWidth() * Shown).roundToInt();
        RenderUtil.RoundedFill(Graphics, X, Y, X + Width, Y + Height, Radius, Fade(ThemeUtil.BORDER));
        RenderUtil.RoundedFill(Graphics, CardLeft, Y + Inset, (CardLeft + SegmentWidth()).roundToInt(), Y + Height - Inset, Radius - Inset / 2, Fade(ThemeUtil.ACCENT));
        Options.forEachIndexed {
            Index: Int, Option: String ->
            val Color: Int = if (Option == Value || SegmentAt(MouseX, MouseY) == Index) ThemeUtil.FOREGROUND else ThemeUtil.MUTED_FOREGROUND;
            val Center: Float = X + Inset + SegmentWidth() * (Index + 0.5f);
            RenderUtil.Text(Graphics, Option, (Center - RenderUtil.TextWidth(Option, Scale) / 2.0f).roundToInt(), Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(Color), Scale);
        };
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        val Index: Int = SegmentAt(MouseX, MouseY);
        if (Index < 0) return false;
        Value = Options[Index];
        return true;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return if (SegmentAt(MouseX, MouseY) >= 0) CursorTypes.POINTING_HAND else null;
    }

    private fun SegmentWidth(): Float {
        return (Width - RenderUtil.ScalePixels(INSET) * 2) / Options.size.toFloat();
    }

    private fun SegmentAt(MouseX: Int, MouseY: Int): Int {
        if (!IsOver(MouseX, MouseY)) return -1;
        return ((MouseX - X - RenderUtil.ScalePixels(INSET)) / SegmentWidth()).toInt().coerceIn(0, Options.size - 1);
    }
}
