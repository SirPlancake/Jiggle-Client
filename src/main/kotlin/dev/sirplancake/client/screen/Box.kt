package dev.sirplancake.client.screen;

import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class Box(val Left: Int, val Top: Int, val Width: Int, val Height: Int) {
    companion object {
        private const val RADIUS: Int = 16;
        private const val SECTION_RADIUS: Int = 12;
        private const val OPACITY: Float = 0.7f;
    }

    val Right: Int = Left + Width;
    val Bottom: Int = Top + Height;

    fun Contains(PointX: Double, PointY: Double): Boolean {
        return PointX >= Left && PointX < Right && PointY >= Top && PointY < Bottom;
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Opacity: Float = 1.0f) {
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.RoundedFill(Graphics, Real(Left), Real(Top), Real(Right), Real(Bottom), RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(ThemeUtil.CARD, OPACITY * Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    fun DrawSection(Graphics: GuiGraphicsExtractor, Opacity: Float, Border: Int = ThemeUtil.BORDER, Fill: Int = ThemeUtil.SURFACE, Radius: Int = SECTION_RADIUS) {
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.RoundedBox(Graphics, Real(Left), Real(Top), Real(Right), Real(Bottom), RenderUtil.ScalePixels(Radius), RenderUtil.WithAlpha(Border, Opacity), RenderUtil.WithAlpha(Fill, Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Real(Value: Int): Int {
        return RenderUtil.ToRealPixels(Value.toDouble());
    }
}
