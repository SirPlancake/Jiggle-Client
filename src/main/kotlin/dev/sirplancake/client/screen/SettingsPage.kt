package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.sirplancake.client.screen.widget.IconButtonWidget;
import dev.sirplancake.client.util.RenderUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class SettingsPage {
    companion object {
        private const val CLOSE_SIZE: Int = 36;
        private const val CLOSE_INSET: Int = 14;
    }

    private val Close: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.CLOSE);

    fun OverClose(PointX: Double, PointY: Double): Boolean {
        return Close.IsOver(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Canvas: Box, MouseX: Int, MouseY: Int, Opacity: Float) {
        val X: Int = RenderUtil.ToRealPixels(MouseX.toDouble());
        val Y: Int = RenderUtil.ToRealPixels(MouseY.toDouble());
        val Size: Int = RenderUtil.ScalePixels(CLOSE_SIZE);
        val Inset: Int = RenderUtil.ScalePixels(CLOSE_INSET);
        Close.SetBounds(RenderUtil.ToRealPixels(Canvas.Right.toDouble()) - Inset - Size, RenderUtil.ToRealPixels(Canvas.Top.toDouble()) + Inset, Size, Size);
        Close.Opacity = Opacity;
        Canvas.Draw(Graphics, Opacity);
        RenderUtil.BeginHighResolution(Graphics);
        Close.Render(Graphics, X, Y);
        RenderUtil.EndHighResolution(Graphics);
        val Cursor: CursorType? = Close.Cursor(X, Y);
        if (Cursor != null) Graphics.requestCursor(Cursor);
    }
}
