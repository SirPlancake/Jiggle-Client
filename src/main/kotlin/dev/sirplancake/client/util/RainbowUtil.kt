package dev.sirplancake.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import kotlin.math.roundToInt;
import kotlin.math.sqrt;

object RainbowUtil {
    private const val LOOP_NANOS: Long = 6_000_000_000L;
    private const val LOOP_WIDTH: Int = 420;
    private const val STEP: Int = 3;
    private const val SATURATION: Float = 0.62f;
    private const val OPAQUE: Int = 0xFF000000.toInt();

    fun Bar(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Bottom: Int, Opacity: Float) {
        val Radius: Float = minOf(Right - Left, Bottom - Top) / 2.0f;
        var X: Int = Left;
        while (X < Right) {
            val Edge: Float = minOf(X - Left, Right - 1 - X) + 0.5f;
            val Width: Int = if (Edge < Radius || Right - X - STEP < Radius) 1 else STEP;
            val Inset: Int = if (Edge < Radius) (Radius - sqrt(Radius * Radius - (Radius - Edge) * (Radius - Edge))).roundToInt() else 0;
            Graphics.fill(X, Top + Inset, X + Width, Bottom - Inset, RenderUtil.WithAlpha(Color(X), Opacity));
            X += Width;
        }
    }

    fun Text(Graphics: GuiGraphicsExtractor, Shown: String, Left: Int, Top: Int, Opacity: Float, Scale: Float) {
        Shown.forEachIndexed {
            Index: Int, Letter: Char ->
            val X: Int = Left + (Minecraft.getInstance().font.width(Shown.take(Index)) * Scale).roundToInt();
            RenderUtil.Text(Graphics, Letter.toString(), X, Top, RenderUtil.WithAlpha(Color(X), Opacity), Scale);
        };
    }

    private fun Color(X: Int): Int {
        val Time: Float = Math.floorMod(System.nanoTime(), LOOP_NANOS).toFloat() / LOOP_NANOS;
        val Hue: Float = Mth.frac(X / (LOOP_WIDTH * RenderUtil.TextScale() / 2.0f) - Time + 1.0f);
        return OPAQUE or Mth.hsvToRgb(Hue, SATURATION, 1.0f);
    }
}
