package dev.sirplancake.client.screen;

import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RainbowUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

class MenuTooltip {
    companion object {
        private const val PADDING: Int = 12;
        private const val OFFSET: Int = 14;
        private const val RADIUS: Int = 5;
        private const val TEXT_HEIGHT: Int = 7;
        private const val ROW_STEP: Int = 10;
        private const val FADE_RATE: Float = 18.0f;
        private const val FOLLOW_RATE: Float = 24.0f;
        private const val HIDDEN: Float = 0.05f;
    }

    private var Shown: List<String> = listOf();
    private var Opacity: Float = 0.0f;
    private var X: Float = 0.0f;
    private var Y: Float = 0.0f;
    private var LastFrame: Long = System.nanoTime();

    fun Draw(Graphics: GuiGraphicsExtractor, Hint: String?, MouseX: Int, MouseY: Int) {
        Draw(Graphics, if (Hint == null) null else listOf(Hint), MouseX, MouseY);
    }

    @JvmName("DrawRows")
    fun Draw(Graphics: GuiGraphicsExtractor, Hint: List<String>?, MouseX: Int, MouseY: Int) {
        val Seconds: Float = AnimationUtil.SecondsSince(LastFrame);
        LastFrame = System.nanoTime();
        val Appearing: Boolean = Opacity < HIDDEN;
        Opacity = AnimationUtil.Approach(Opacity, if (Hint != null) 1.0f else 0.0f, FADE_RATE, Seconds);
        if (Hint != null) Shown = Hint;
        if (Shown.isEmpty()) return;

        val Game: Minecraft = Minecraft.getInstance();
        val Padding: Int = RenderUtil.ScalePixels(PADDING);
        val Offset: Int = RenderUtil.ScalePixels(OFFSET);
        val FullHeight: Float = TEXT_HEIGHT + ROW_STEP * (Shown.size - 1.0f);
        val Scale: Float = minOf(RenderUtil.TextScale(), (Game.window.height - Padding * 2) / FullHeight);
        val Width: Int = Shown.maxOf {
            Row: String -> RenderUtil.TextWidth(Row, Scale);
        } + Padding * 2;
        val Height: Int = (FullHeight * Scale).roundToInt() + Padding * 2;
        if (Hint != null) {
            val TargetX: Float = (if (MouseX + Offset + Width <= Game.window.width) MouseX + Offset else maxOf(0, MouseX - Offset - Width)).toFloat();
            val TargetY: Float = minOf(MouseY + Offset, Game.window.height - Height).coerceAtLeast(0).toFloat();
            X = if (Appearing) TargetX else AnimationUtil.Approach(X, TargetX, FOLLOW_RATE, Seconds);
            Y = if (Appearing) TargetY else AnimationUtil.Approach(Y, TargetY, FOLLOW_RATE, Seconds);
        }
        if (Opacity < HIDDEN) return;

        val Left: Int = X.roundToInt();
        val Top: Int = Y.roundToInt();
        Graphics.nextStratum();
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Width, Top + Height, RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(ThemeUtil.BORDER, Opacity), RenderUtil.WithAlpha(ThemeUtil.CARD, Opacity));
        Shown.forEachIndexed {
            Index: Int, Row: String -> RainbowUtil.Line(Graphics, Row, Left + Padding, Top + Padding + (ROW_STEP * Index * Scale).roundToInt(), Opacity, Scale);
        };
        RenderUtil.EndHighResolution(Graphics);
    }
}
