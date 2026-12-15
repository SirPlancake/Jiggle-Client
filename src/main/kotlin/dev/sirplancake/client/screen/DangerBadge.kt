package dev.sirplancake.client.screen;

import dev.sirplancake.client.screen.widget.IconButtonWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

object DangerBadge {
    const val TEXT: String = "Dangerous feature. Use it at your own risk.";
    private const val ICON: String = "warning";
    private const val ICON_SIZE: Int = 17;
    private const val GAP: Int = 6;
    private const val RADIUS: Int = 6;
    private const val HOVER_OPACITY: Float = 0.24f;

    fun Size(): Int {
        return RenderUtil.ScalePixels(IconButtonWidget.SIZE);
    }

    fun LeftOf(ControlLeft: Int): Int {
        return ControlLeft - RenderUtil.ScalePixels(GAP) - Size();
    }

    fun Contains(Left: Int, CenterY: Int, PointX: Int, PointY: Int): Boolean {
        val Top: Int = CenterY - Size() / 2;
        return PointX >= Left && PointX < Left + Size() && PointY >= Top && PointY < Top + Size();
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Hover: Transition, Left: Int, CenterY: Int, PointX: Int, PointY: Int, Opacity: Float) {
        val Top: Int = CenterY - Size() / 2;
        val Fill: Float = Hover.Toward(Contains(Left, CenterY, PointX, PointY)) * HOVER_OPACITY;
        RenderUtil.RoundedFill(Graphics, Left, Top, Left + Size(), Top + Size(), RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(ThemeUtil.DANGER, Fill * Opacity));
        RenderUtil.Icon(Graphics, ICON, Left, Top, Size(), Size(), ICON_SIZE, RenderUtil.WithAlpha(ThemeUtil.DANGER, Opacity));
    }
}
