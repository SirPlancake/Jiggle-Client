package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

class WidgetList(private val Rows: List<SettingRow>) {
    companion object {
        private const val PADDING: Int = 18;
        private const val ROW_HEIGHT: Int = 48;
        private const val LABEL_WIDTH: Int = 170;
        private const val SCROLL_GUTTER: Int = 18;
    }

    private var Area: Box = Box(0, 0, 0, 0);
    private var Dragging: BaseWidget? = null;
    private val Scroller: Scrollbar = Scrollbar();
    private val Tooltip: MenuTooltip = MenuTooltip();

    fun HasOverlay(): Boolean {
        return Overlay() != null;
    }

    fun Press(PointX: Double, PointY: Double) {
        val X: Int = RenderUtil.ToRealPixels(PointX);
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        val Open: BaseWidget? = Overlay();
        if (Open != null) {
            if (Open.MouseClicked(X, Y)) Dragging = Open;
            return;
        }
        val Clicked: BaseWidget? = if (Scroller.Over(PointX, PointY)) null else WidgetAt(PointX, PointY);
        Rows.forEach {
            Row: SettingRow -> if (Row.Control != Clicked) Row.Control.Blur();
        };
        if (Scroller.Press(PointX, PointY) || Clicked == null) return;
        Clicked.Focused = true;
        if (Clicked.MouseClicked(X, Y)) Dragging = Clicked;
    }

    fun Drag(PointX: Double, PointY: Double) {
        Scroller.Drag(PointY);
        Dragging?.MouseDragged(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    fun Release() {
        Scroller.Release();
        Dragging?.MouseReleased();
        Dragging = null;
    }

    fun Blur() {
        Release();
        Rows.forEach {
            Row: SettingRow -> Row.Control.Blur();
        };
    }

    fun Scroll(Amount: Double) {
        if (Overlay()?.IsModal() == true) return;
        Blur();
        Scroller.Scroll(-(Amount * ToGuiPixels(ROW_HEIGHT)).roundToInt());
    }

    fun Type(Text: String): Boolean {
        val Target: BaseWidget = Typing() ?: return false;
        Target.CharTyped(Text);
        return true;
    }

    fun KeyPressed(Key: Int, Modifiers: Int): Boolean {
        val Target: BaseWidget = Typing() ?: return false;
        Target.KeyPressed(Key, Modifiers);
        return true;
    }

    fun CloseOverlay(): Boolean {
        val Open: BaseWidget = Overlay() ?: return false;
        Open.Blur();
        return true;
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Visible: Box, MouseX: Int, MouseY: Int, Opacity: Float) {
        Layout(Visible, Opacity);
        val X: Int = RenderUtil.ToRealPixels(MouseX.toDouble());
        val Y: Int = RenderUtil.ToRealPixels(MouseY.toDouble());
        val Open: BaseWidget? = Overlay();
        val Inside: Boolean = Open == null && Area.Contains(MouseX.toDouble(), MouseY.toDouble());
        Graphics.enableScissor(Area.Left, Area.Top, Area.Right, Area.Bottom);
        RenderUtil.BeginHighResolution(Graphics);
        Rows.forEach {
            Row: SettingRow -> DrawRow(Graphics, Row, if (Inside) X else -1, if (Inside) Y else -1, Opacity);
        };
        RenderUtil.EndHighResolution(Graphics);
        Graphics.disableScissor();
        Scroller.Draw(Graphics, MouseX, MouseY, Opacity);
        val Cursor: CursorType? = Dragging?.Cursor(X, Y) ?: Open?.Cursor(X, Y) ?: HoverCursor(MouseX.toDouble(), MouseY.toDouble());
        if (Cursor != null) Graphics.requestCursor(Cursor);
    }

    fun DrawOverlay(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val X: Int = RenderUtil.ToRealPixels(MouseX.toDouble());
        val Y: Int = RenderUtil.ToRealPixels(MouseY.toDouble());
        val Open: BaseWidget? = Overlay();
        if (Open != null) {
            Graphics.nextStratum();
            RenderUtil.BeginHighResolution(Graphics);
            Open.RenderOverlay(Graphics, X, Y);
            RenderUtil.EndHighResolution(Graphics);
        }
        val Hint: String? = if (Open == null) WidgetAt(MouseX.toDouble(), MouseY.toDouble())?.Hint else null;
        Tooltip.Draw(Graphics, Hint, X, Y);
    }

    private fun DrawRow(Graphics: GuiGraphicsExtractor, Row: SettingRow, MouseX: Int, MouseY: Int, Opacity: Float) {
        val Scale: Float = RenderUtil.TextScale();
        val CenterY: Int = RenderUtil.ToRealPixels(Row.Bounds.Top + Row.Bounds.Height / 2.0);
        RenderUtil.Text(Graphics, Row.Label, RenderUtil.ToRealPixels(Row.Bounds.Left.toDouble()), CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale);
        Row.Control.Render(Graphics, MouseX, MouseY);
    }

    private fun HoverCursor(PointX: Double, PointY: Double): CursorType? {
        if (Overlay() != null) return null;
        if (Scroller.Over(PointX, PointY)) return CursorTypes.POINTING_HAND;
        return WidgetAt(PointX, PointY)?.Cursor(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    private fun Layout(Visible: Box, Opacity: Float) {
        val Padding: Int = ToGuiPixels(PADDING);
        val RowHeight: Int = ToGuiPixels(ROW_HEIGHT);
        Area = Box(Visible.Left, Visible.Top + 1, Visible.Width, Visible.Height - 2);
        Scroller.Update(Area, RowHeight * Rows.size + Padding);
        val Top: Int = Area.Top + Padding / 2 - Scroller.Offset();
        Rows.forEachIndexed {
            Index: Int, Row: SettingRow ->
            Row.Bounds = Box(Area.Left + Padding, Top + RowHeight * Index, Area.Width - Padding * 2 - ToGuiPixels(SCROLL_GUTTER), RowHeight);
            Place(Row, Opacity);
        };
    }

    private fun Place(Row: SettingRow, Opacity: Float) {
        val Left: Int = RenderUtil.ToRealPixels(Row.Bounds.Left.toDouble()) + RenderUtil.ScalePixels(LABEL_WIDTH);
        val Width: Int = Row.Width?.invoke() ?: (RenderUtil.ToRealPixels(Row.Bounds.Right.toDouble()) - Left);
        val Height: Int = RenderUtil.ScalePixels(Row.Height);
        Row.Control.SetBounds(Left, RenderUtil.ToRealPixels(Row.Bounds.Top + Row.Bounds.Height / 2.0) - Height / 2, Width, Height);
        Row.Control.Opacity = Opacity;
    }

    private fun WidgetAt(PointX: Double, PointY: Double): BaseWidget? {
        if (!Area.Contains(PointX, PointY)) return null;
        val X: Int = RenderUtil.ToRealPixels(PointX);
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        return Rows.firstOrNull {
            Row: SettingRow -> Row.Control.IsOver(X, Y);
        }?.Control;
    }

    private fun Overlay(): BaseWidget? {
        return Rows.firstOrNull {
            Row: SettingRow -> Row.Control.HasOverlay();
        }?.Control;
    }

    private fun Typing(): BaseWidget? {
        return Rows.firstOrNull {
            Row: SettingRow -> Row.Control.IsTyping();
        }?.Control;
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / Minecraft.getInstance().window.guiScale;
    }
}
