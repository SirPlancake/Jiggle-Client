package dev.sirplancake.client.screen;

import dev.sirplancake.client.util.AnimationUtil;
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
        private const val FADE_RATE: Float = 18.0f;
        private const val FOLLOW_RATE: Float = 24.0f;
        private const val HIDDEN: Float = 0.05f;
    }

    private var Text: String = "";
    private var Opacity: Float = 0.0f;
    private var X: Float = 0.0f;
    private var Y: Float = 0.0f;
    private var LastFrame: Long = System.nanoTime();

    fun Draw(Graphics: GuiGraphicsExtractor, Hint: String?, MouseX: Int, MouseY: Int) {
        val Seconds: Float = AnimationUtil.SecondsSince(LastFrame);
        LastFrame = System.nanoTime();
        val Appearing: Boolean = Opacity < HIDDEN;
        Opacity = AnimationUtil.Approach(Opacity, if (Hint != null) 1.0f else 0.0f, FADE_RATE, Seconds);
        if (Hint != null) Text = Hint;
        if (Text.isEmpty()) return;

        val Game: Minecraft = Minecraft.getInstance();
        val Scale: Float = RenderUtil.TextScale();
        val Padding: Int = RenderUtil.ScalePixels(PADDING);
        val Offset: Int = RenderUtil.ScalePixels(OFFSET);
        val Width: Int = ((Game.font.width(Text) - 1) * Scale).roundToInt() + Padding * 2;
        val Height: Int = (TEXT_HEIGHT * Scale).roundToInt() + Padding * 2;
        if (Hint != null) {
            val TargetX: Float = (if (MouseX + Offset + Width <= Game.window.width) MouseX + Offset else maxOf(0, MouseX - Offset - Width)).toFloat();
            val TargetY: Float = (if (MouseY + Offset + Height <= Game.window.height) MouseY + Offset else maxOf(0, MouseY - Offset - Height)).toFloat();
            X = if (Appearing) TargetX else AnimationUtil.Approach(X, TargetX, FOLLOW_RATE, Seconds);
            Y = if (Appearing) TargetY else AnimationUtil.Approach(Y, TargetY, FOLLOW_RATE, Seconds);
        }
        if (Opacity < HIDDEN) return;

        val Left: Int = X.roundToInt();
        val Top: Int = Y.roundToInt();
        Graphics.nextStratum();
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Width, Top + Height, RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(ThemeUtil.BORDER, Opacity), RenderUtil.WithAlpha(ThemeUtil.CARD, Opacity));
        RenderUtil.CenteredText(Graphics, Game.font, Text, Left + Width / 2.0f, Top + Height / 2.0f, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }
}
