package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.widget.HintIconWidget;
import dev.sirplancake.client.screen.widget.IconButtonWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class ModuleRow(private val Module: Module) {
    companion object {
        private const val PADDING: Int = 16;
        private const val GEAR_GAP: Int = 12;
    }

    val Label: String = Module.Name;
    val Category: Int = Module.Category;
    private val Icons: List<HintIconWidget> = HintIconWidget.For(Module);
    private val HasSettings: Boolean = Module.Settings().isNotEmpty();
    var Bounds: Box = Box(0, 0, 0, 0);
    private val Switch: SwitchWidget = SwitchWidget(Module.Enabled) {
        Value: Boolean -> Module.Enabled = Value;
    };
    private val Gear: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.GEAR);

    fun Matches(Query: String): Boolean {
        return Label.contains(Query, true) || Module.Description.contains(Query, true) || Module.Floors.contains(Query, true);
    }

    fun Settings(): Map<String, List<SettingRow>> {
        return Module.Settings();
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Opacity: Float) {
        Bounds.DrawSection(Graphics, Opacity);
        val Left: Int = RenderUtil.ToRealPixels(Bounds.Left.toDouble()) + RenderUtil.ScalePixels(PADDING);
        val Right: Int = RenderUtil.ToRealPixels(Bounds.Right.toDouble()) - RenderUtil.ScalePixels(PADDING);
        val CenterY: Int = RenderUtil.ToRealPixels(Bounds.Top + Bounds.Height / 2.0);
        val SwitchWidth: Int = RenderUtil.ScalePixels(SwitchWidget.WIDTH);
        val SwitchHeight: Int = RenderUtil.ScalePixels(SwitchWidget.HEIGHT);
        val GearSize: Int = RenderUtil.ScalePixels(IconButtonWidget.SIZE);
        Switch.SetBounds(Right - SwitchWidth, CenterY - SwitchHeight / 2, SwitchWidth, SwitchHeight);
        Gear.SetBounds(Switch.X - RenderUtil.ScalePixels(GEAR_GAP) - GearSize, CenterY - GearSize / 2, GearSize, GearSize);
        Switch.Opacity = Opacity;
        Gear.Opacity = Opacity;
        RenderUtil.BeginHighResolution(Graphics);
        val Scale: Float = RenderUtil.TextScale();
        RenderUtil.Text(Graphics, Label, Left, CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale);
        HintIconWidget.RenderAll(Graphics, Icons, if (HasSettings) Gear.X else Gear.X + GearSize + RenderUtil.ScalePixels(HintIconWidget.GAP), CenterY, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()), Opacity);
        if (HasSettings) Gear.Render(Graphics, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        Switch.Render(Graphics, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        RenderUtil.EndHighResolution(Graphics);
    }

    fun PressSwitch(PointX: Double, PointY: Double): Boolean {
        return Switch.MouseClicked(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    fun PressGear(PointX: Double, PointY: Double): Boolean {
        return HasSettings && Gear.MouseClicked(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    fun Cursor(PointX: Double, PointY: Double): CursorType? {
        val X: Int = RenderUtil.ToRealPixels(PointX);
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        return Switch.Cursor(X, Y) ?: if (HasSettings) Gear.Cursor(X, Y) else null;
    }
}
