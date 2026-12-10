package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import kotlin.math.abs;
import kotlin.math.roundToInt;

class RangeWidget(private val Minimum: Int, private val Maximum: Int, private var Low: Int, private var High: Int) : BaseWidget() {
    private enum class Thumb {
        NONE, LOW, HIGH
    }

    companion object {
        const val HEIGHT: Int = 28;
        private const val TRACK_HEIGHT: Int = 6;
        private const val THUMB_SIZE: Int = 18;
        private const val BOX_WIDTH: Int = 52;
        private const val BOX_GAP: Int = 12;
    }

    private val LowBox: NumberInputWidget = NumberInputWidget(Minimum, Maximum, Low) {
        Typed: Int -> Set(minOf(Typed, High), High);
    };
    private val HighBox: NumberInputWidget = NumberInputWidget(Minimum, Maximum, High) {
        Typed: Int -> Set(Low, maxOf(Typed, Low));
    };
    private var Dragging: Thumb = Thumb.NONE;
    private val LowHighlight: Transition = Transition();
    private val HighHighlight: Transition = Transition();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Middle: Int = Y + Height / 2;
        val Track: Int = RenderUtil.ScalePixels(TRACK_HEIGHT);
        val Box: Int = RenderUtil.ScalePixels(BOX_WIDTH);
        LowBox.SetBounds(X, Y, Box, Height);
        HighBox.SetBounds(X + Width - Box, Y, Box, Height);
        LowBox.Opacity = Opacity;
        HighBox.Opacity = Opacity;
        LowBox.Render(Graphics, MouseX, MouseY);
        HighBox.Render(Graphics, MouseX, MouseY);
        RenderUtil.RoundedFill(Graphics, TrackLeft(), Middle - Track / 2, TrackRight(), Middle - Track / 2 + Track, Track / 2, Fade(ThemeUtil.BORDER));
        RenderUtil.RoundedFill(Graphics, PositionOf(Low), Middle - Track / 2, PositionOf(High), Middle - Track / 2 + Track, Track / 2, Fade(ThemeUtil.ACCENT));
        val Hovered: Thumb = if (IsOverTrack(MouseX, MouseY)) Nearest(MouseX) else Thumb.NONE;
        DrawThumb(Graphics, PositionOf(Low), LowHighlight.Toward(Dragging == Thumb.LOW || Hovered == Thumb.LOW));
        DrawThumb(Graphics, PositionOf(High), HighHighlight.Toward(Dragging == Thumb.HIGH || Hovered == Thumb.HIGH));
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        Blur();
        if (LowBox.MouseClicked(MouseX, MouseY) || HighBox.MouseClicked(MouseX, MouseY)) return true;
        if (!IsOverTrack(MouseX, MouseY)) return false;
        Dragging = Nearest(MouseX);
        MouseDragged(MouseX, MouseY);
        return true;
    }

    override fun MouseDragged(MouseX: Int, MouseY: Int) {
        if (Dragging == Thumb.NONE) {
            LowBox.MouseDragged(MouseX, MouseY);
            HighBox.MouseDragged(MouseX, MouseY);
            return;
        }
        val Fraction: Float = ((MouseX - TrackLeft()).toFloat() / maxOf(1, TrackRight() - TrackLeft())).coerceIn(0.0f, 1.0f);
        val Next: Int = Minimum + ((Maximum - Minimum) * Fraction).roundToInt();
        if (Dragging == Thumb.LOW) Set(minOf(Next, High), High) else Set(Low, maxOf(Next, Low));
    }

    override fun MouseReleased() {
        Dragging = Thumb.NONE;
    }

    override fun IsTyping(): Boolean {
        return LowBox.IsTyping() || HighBox.IsTyping();
    }

    override fun Blur() {
        LowBox.Finish(true);
        HighBox.Finish(true);
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        LowBox.KeyPressed(Key, Modifiers);
        HighBox.KeyPressed(Key, Modifiers);
    }

    override fun CharTyped(Text: String) {
        LowBox.CharTyped(Text);
        HighBox.CharTyped(Text);
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        if (Dragging != Thumb.NONE || IsOverTrack(MouseX, MouseY)) return CursorTypes.POINTING_HAND;
        return LowBox.Cursor(MouseX, MouseY) ?: HighBox.Cursor(MouseX, MouseY);
    }

    private fun DrawThumb(Graphics: GuiGraphicsExtractor, Center: Int, Progress: Float) {
        val Size: Int = ThumbSize();
        val Top: Int = Y + Height / 2 - Size / 2;
        RenderUtil.RoundedBox(Graphics, Center - Size / 2, Top, Center - Size / 2 + Size, Top + Size, Size / 2, Fade(ARGB.srgbLerp(Progress, ThemeUtil.ACCENT, ThemeUtil.FOREGROUND)), Fade(ThemeUtil.FOREGROUND));
    }

    private fun Set(NextLow: Int, NextHigh: Int) {
        Low = NextLow;
        High = NextHigh;
        LowBox.Show(Low);
        HighBox.Show(High);
    }

    private fun Nearest(MouseX: Int): Thumb {
        val ToLow: Int = abs(MouseX - PositionOf(Low));
        val ToHigh: Int = abs(MouseX - PositionOf(High));
        return if (ToLow < ToHigh || ToLow == ToHigh && MouseX < PositionOf(Low)) Thumb.LOW else Thumb.HIGH;
    }

    private fun IsOverTrack(MouseX: Int, MouseY: Int): Boolean {
        return IsOver(MouseX, MouseY) && MouseX >= TrackLeft() - ThumbSize() / 2 && MouseX < TrackRight() + ThumbSize() / 2;
    }

    private fun PositionOf(Value: Int): Int {
        return TrackLeft() + ((TrackRight() - TrackLeft()) * (Value - Minimum).toFloat() / maxOf(1, Maximum - Minimum)).roundToInt();
    }

    private fun TrackLeft(): Int {
        return X + RenderUtil.ScalePixels(BOX_WIDTH) + RenderUtil.ScalePixels(BOX_GAP) + ThumbSize() / 2;
    }

    private fun TrackRight(): Int {
        return X + Width - RenderUtil.ScalePixels(BOX_WIDTH) - RenderUtil.ScalePixels(BOX_GAP) - ThumbSize() / 2;
    }

    private fun ThumbSize(): Int {
        return RenderUtil.ScalePixels(THUMB_SIZE);
    }
}
