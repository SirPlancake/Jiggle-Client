package dev.sirplancake.client.screen;

import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import kotlin.math.roundToInt;

class Scrollbar {
    companion object {
        private const val WIDTH: Int = 4;
        private const val GROWTH: Int = 4;
        private const val INSET: Int = 10;
        private const val EDGE: Int = 10;
        private const val REACH: Int = 6;
        private const val SMOOTH_RATE: Float = 18.0f;
    }

    private var Area: Box = Box(0, 0, 0, 0);
    private var Furthest: Int = 0;
    private var Target: Int = 0;
    private var Shown: Float = 0.0f;
    private var Grab: Int? = null;
    private var LastFrame: Long = System.nanoTime();
    private val Hover: Transition = Transition();

    fun Update(Visible: Box, ContentHeight: Int) {
        Area = Visible;
        Furthest = maxOf(0, ContentHeight - Visible.Height);
        Target = Target.coerceIn(0, Furthest);
        Shown = AnimationUtil.Approach(Shown, Target.toFloat(), SMOOTH_RATE, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
    }

    fun Offset(): Int {
        return Shown.roundToInt();
    }

    fun Scroll(Distance: Int) {
        Target = (Target + Distance).coerceIn(0, Furthest);
    }

    fun Over(PointX: Double, PointY: Double): Boolean {
        if (Furthest == 0) return false;
        val X: Int = RenderUtil.ToRealPixels(PointX);
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        val Reach: Int = RenderUtil.ScalePixels(REACH);
        return X >= Center() - Reach && X < Center() + Reach && Y >= TrackTop() && Y < TrackTop() + TrackHeight();
    }

    fun Press(PointX: Double, PointY: Double): Boolean {
        if (!Over(PointX, PointY)) return false;
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        Grab = if (Y >= ThumbTop() && Y < ThumbTop() + ThumbHeight()) Y - ThumbTop() else ThumbHeight() / 2;
        Drag(PointY);
        return true;
    }

    fun Drag(PointY: Double) {
        val Held: Int = Grab ?: return;
        val Travel: Int = TrackHeight() - ThumbHeight();
        if (Travel <= 0) return;
        Target = ((RenderUtil.ToRealPixels(PointY) - Held - TrackTop()).toFloat() / Travel * Furthest).roundToInt().coerceIn(0, Furthest);
        Shown = Target.toFloat();
    }

    fun Release() {
        Grab = null;
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Opacity: Float) {
        if (Furthest == 0) return;
        val Progress: Float = Hover.Toward(Grab != null || Over(MouseX.toDouble(), MouseY.toDouble()));
        val Width: Int = RenderUtil.ScalePixels(WIDTH) + (RenderUtil.ScalePixels(GROWTH) * Progress).roundToInt();
        val Left: Int = Center() - Width / 2;
        val Thumb: Int = ARGB.srgbLerp(Progress, ThemeUtil.HOVER_BORDER, ThemeUtil.MUTED_FOREGROUND);
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.RoundedFill(Graphics, Left, TrackTop(), Left + Width, TrackTop() + TrackHeight(), Width / 2, RenderUtil.WithAlpha(ThemeUtil.BORDER, Opacity * Progress));
        RenderUtil.RoundedFill(Graphics, Left, ThumbTop(), Left + Width, ThumbTop() + ThumbHeight(), Width / 2, RenderUtil.WithAlpha(Thumb, Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Center(): Int {
        return RenderUtil.ToRealPixels(Area.Right.toDouble()) - RenderUtil.ScalePixels(INSET);
    }

    private fun TrackTop(): Int {
        return RenderUtil.ToRealPixels(Area.Top.toDouble()) + RenderUtil.ScalePixels(EDGE);
    }

    private fun TrackHeight(): Int {
        return RenderUtil.ToRealPixels(Area.Height.toDouble()) - RenderUtil.ScalePixels(EDGE) * 2;
    }

    private fun ThumbHeight(): Int {
        return maxOf(RenderUtil.ScalePixels(WIDTH) * 8, TrackHeight() * Area.Height / (Area.Height + Furthest));
    }

    private fun ThumbTop(): Int {
        return TrackTop() + ((TrackHeight() - ThumbHeight()) * Shown / maxOf(1, Furthest)).roundToInt();
    }
}
