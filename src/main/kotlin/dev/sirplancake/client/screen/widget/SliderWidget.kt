package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import kotlin.math.roundToInt;

class SliderWidget(private val Minimum: Int, private val Maximum: Int, private var Value: Int, Label: (Int) -> String = Int::toString, private val OnChange: (Int) -> Unit) : BaseWidget() {
    companion object {
        const val HEIGHT: Int = 28;
        private const val TRACK_HEIGHT: Int = 6;
        private const val THUMB_SIZE: Int = 18;
        private const val BOX_WIDTH: Int = 60;
        private const val BOX_GAP: Int = 12;
    }

    private val Number: NumberInputWidget = NumberInputWidget(Minimum, Maximum, Value, Label) {
        Typed: Int -> Set(Typed);
    };
    private var Dragging: Boolean = false;
    private val Highlight: Transition = Transition();

    override fun IsTyping(): Boolean {
        return Number.IsTyping();
    }

    override fun Blur() {
        Number.Finish(true);
        Focused = false;
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Left: Int = TrackLeft();
        val Right: Int = TrackRight();
        val Middle: Int = Y + Height / 2;
        val Track: Int = RenderUtil.ScalePixels(TRACK_HEIGHT);
        val Filled: Int = Left + ((Right - Left) * (Value - Minimum).toFloat() / maxOf(1, Maximum - Minimum)).roundToInt();
        val Thumb: Int = ThumbSize();
        Number.SetBounds(X + Width - RenderUtil.ScalePixels(BOX_WIDTH), Y, RenderUtil.ScalePixels(BOX_WIDTH), Height);
        Number.Fill = Fill;
        Number.Opacity = Opacity;
        Number.Render(Graphics, MouseX, MouseY);
        RenderUtil.RoundedFill(Graphics, Left, Middle - Track / 2, Right, Middle - Track / 2 + Track, Track / 2, Fade(ThemeUtil.BORDER));
        RenderUtil.RoundedFill(Graphics, Left, Middle - Track / 2, Filled, Middle - Track / 2 + Track, Track / 2, Fade(ThemeUtil.ACCENT));
        val Ring: Int = ARGB.srgbLerp(Highlight.Toward(Dragging || IsOverTrack(MouseX, MouseY)), ThemeUtil.ACCENT, ThemeUtil.FOREGROUND);
        RenderUtil.RoundedBox(Graphics, Filled - Thumb / 2, Middle - Thumb / 2, Filled - Thumb / 2 + Thumb, Middle - Thumb / 2 + Thumb, Thumb / 2, Fade(Ring), Fade(ThemeUtil.FOREGROUND));
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (Number.MouseClicked(MouseX, MouseY)) return true;
        Number.Finish(true);
        if (!IsOverTrack(MouseX, MouseY)) return false;
        Dragging = true;
        MouseDragged(MouseX, MouseY);
        return true;
    }

    override fun MouseDragged(MouseX: Int, MouseY: Int) {
        if (!Dragging) {
            Number.MouseDragged(MouseX, MouseY);
            return;
        }
        val Fraction: Float = ((MouseX - TrackLeft()).toFloat() / maxOf(1, TrackRight() - TrackLeft())).coerceIn(0.0f, 1.0f);
        Set(Minimum + ((Maximum - Minimum) * Fraction).roundToInt());
    }

    override fun MouseReleased() {
        Dragging = false;
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        Number.KeyPressed(Key, Modifiers);
    }

    override fun CharTyped(Text: String) {
        Number.CharTyped(Text);
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        if (Dragging || IsOverTrack(MouseX, MouseY)) return CursorTypes.POINTING_HAND;
        return Number.Cursor(MouseX, MouseY);
    }

    private fun Set(Next: Int) {
        Number.Show(Next);
        if (Next == Value) return;
        Value = Next;
        OnChange(Value);
    }

    private fun IsOverTrack(MouseX: Int, MouseY: Int): Boolean {
        return IsOver(MouseX, MouseY) && MouseX < TrackRight() + ThumbSize() / 2;
    }

    private fun TrackLeft(): Int {
        return X + ThumbSize() / 2;
    }

    private fun TrackRight(): Int {
        return X + Width - RenderUtil.ScalePixels(BOX_WIDTH) - RenderUtil.ScalePixels(BOX_GAP) - ThumbSize() / 2;
    }

    private fun ThumbSize(): Int {
        return RenderUtil.ScalePixels(THUMB_SIZE);
    }
}
