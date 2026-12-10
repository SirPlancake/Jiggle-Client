package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.sirplancake.client.screen.widget.IconButtonWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class ModuleRow(private val Label: String, private val Description: String, val Category: Int, Enabled: Boolean, Change: (Boolean) -> Unit) {
    companion object {
        private const val PADDING: Int = 16;
        private const val GEAR_GAP: Int = 12;
    }

    var Bounds: Box = Box(0, 0, 0, 0);
    private val Switch: SwitchWidget = SwitchWidget(Enabled, Change);
    private val Gear: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.GEAR);

    fun Matches(Query: String): Boolean {
        return Label.contains(Query, true) || Description.contains(Query, true);
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Opacity: Float) {
        Bounds.DrawSection(Graphics, Opacity);
        val Left: Int = RenderUtil.ToRealPixels(Bounds.Left.toDouble()) + RenderUtil.ScalePixels(PADDING);
        val Right: Int = RenderUtil.ToRealPixels(Bounds.Right.toDouble()) - RenderUtil.ScalePixels(PADDING);
        val CenterY: Int = RenderUtil.ToRealPixels(Bounds.Top + Bounds.Height / 2.0);
        val SwitchWidth: Int = RenderUtil.ScalePixels(SwitchWidget.WIDTH);
        val SwitchHeight: Int = RenderUtil.ScalePixels(SwitchWidget.HEIGHT);
        val GearSize: Int = RenderUtil.ScalePixels(IconButtonWidget.SIZE);
        val Scale: Float = RenderUtil.TextScale();
        Switch.SetBounds(Right - SwitchWidth, CenterY - SwitchHeight / 2, SwitchWidth, SwitchHeight);
        Gear.SetBounds(Switch.X - RenderUtil.ScalePixels(GEAR_GAP) - GearSize, CenterY - GearSize / 2, GearSize, GearSize);
        Switch.Opacity = Opacity;
        Gear.Opacity = Opacity;
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Text(Graphics, Label, Left, CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale);
        Gear.Render(Graphics, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        Switch.Render(Graphics, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        RenderUtil.EndHighResolution(Graphics);
    }

    fun PressSwitch(PointX: Double, PointY: Double): Boolean {
        return Switch.MouseClicked(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    fun PressGear(PointX: Double, PointY: Double): Boolean {
        return Gear.MouseClicked(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    fun Cursor(PointX: Double, PointY: Double): CursorType? {
        val X: Int = RenderUtil.ToRealPixels(PointX);
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        return Switch.Cursor(X, Y) ?: Gear.Cursor(X, Y);
    }
}
