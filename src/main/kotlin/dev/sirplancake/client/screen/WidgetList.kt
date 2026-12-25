package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

class WidgetList(private val Rows: List<SettingRow>, private val Columns: Int = 1, private val Cards: Boolean = false) {
    companion object {
        private const val PADDING: Int = 18;
        private const val ROW_HEIGHT: Int = 48;
        private const val LABEL_GAP: Int = 20;
        private const val LABEL_MARGIN: Int = 6;
        private const val SMALLEST_LABEL: Float = 0.5f;
        private const val SCROLL_GUTTER: Int = 18;
        private const val CARD_HEIGHT: Int = 62;
        private const val CARD_GAP: Int = 10;
        private const val CARD_PADDING: Int = 16;
        private const val CARD_INSET: Int = 14;
        private const val CARD_RADIUS: Int = 6;
    }

    private var Area: Box = Box(0, 0, 0, 0);
    private var Dragging: BaseWidget? = null;
    private val Scroller: Scrollbar = if (Cards) Scrollbar(CARD_INSET, 0) else Scrollbar();
    private val Tooltip: MenuTooltip = MenuTooltip();

    fun HasOverlay(): Boolean {
        return Overlay() != null;
    }

    fun IsEmpty(): Boolean {
        return Rows.isEmpty();
    }

    fun Contains(PointX: Double, PointY: Double): Boolean {
        return Area.Contains(PointX, PointY);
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
        if (Cards) Rows.forEach {
            Row: SettingRow -> Row.Bounds.DrawSection(Graphics, Opacity, Radius = CARD_RADIUS);
        };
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
        val Hint: String? = if (Open == null) DangerHint(MouseX.toDouble(), MouseY.toDouble()) else null;
        Tooltip.Draw(Graphics, Hint, X, Y);
    }

    private fun DrawRow(Graphics: GuiGraphicsExtractor, Row: SettingRow, MouseX: Int, MouseY: Int, Opacity: Float) {
        val CenterY: Int = RenderUtil.ToRealPixels(Row.Bounds.Top + Row.Bounds.Height / 2.0);
        val Left: Int = RenderUtil.ToRealPixels(Row.Bounds.Left.toDouble()) + if (Cards) RenderUtil.ScalePixels(CARD_PADDING) else 0;
        val Scale: Float = LabelScale(Row, Left);
        val Added: String? = Row.Added;
        if (Added == null) RenderUtil.Text(Graphics, Row.Label, Left, CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale) else FeatureLabel.Draw(Graphics, Row.Label, Added, Left, CenterY, Scale, Opacity);
        if (Row.Dangerous) DangerBadge.Draw(Graphics, Row.Badge, DangerBadge.LeftOf(Row.Control.X), CenterY, MouseX, MouseY, Opacity);
        Row.Control.Render(Graphics, MouseX, MouseY);
    }

    private fun LabelScale(Row: SettingRow, Left: Int): Float {
        val Scale: Float = RenderUtil.TextScale();
        val Edge: Int = if (Row.Dangerous) DangerBadge.LeftOf(Row.Control.X) else Row.Control.X;
        val Room: Int = Edge - RenderUtil.ScalePixels(LABEL_MARGIN) - Left;
        return Scale * (Room.toFloat() / RenderUtil.TextWidth(Row.Label, Scale)).coerceIn(SMALLEST_LABEL, 1.0f);
    }

    private fun DangerHint(PointX: Double, PointY: Double): String? {
        if (!Area.Contains(PointX, PointY)) return null;
        val X: Int = RenderUtil.ToRealPixels(PointX);
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        val Over: Boolean = Rows.any {
            Row: SettingRow ->
            val CenterY: Int = RenderUtil.ToRealPixels(Row.Bounds.Top + Row.Bounds.Height / 2.0);
            Row.Dangerous && DangerBadge.Contains(DangerBadge.LeftOf(Row.Control.X), CenterY, X, Y);
        };
        return if (Over) DangerBadge.TEXT else null;
    }

    private fun HoverCursor(PointX: Double, PointY: Double): CursorType? {
        if (Overlay() != null) return null;
        if (Scroller.Over(PointX, PointY)) return CursorTypes.POINTING_HAND;
        return WidgetAt(PointX, PointY)?.Cursor(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    private fun Layout(Visible: Box, Opacity: Float) {
        val Edge: Int = ToGuiPixels(if (Cards) CARD_INSET else PADDING);
        val Gap: Int = if (Cards) ToGuiPixels(CARD_GAP) else 0;
        val RowHeight: Int = ToGuiPixels(if (Cards) CARD_HEIGHT else ROW_HEIGHT);
        val Lines: Int = (Rows.size + Columns - 1) / Columns;
        val Content: Int = if (Cards) RowHeight * Lines - Gap else RowHeight * Lines + Edge;
        Area = if (Cards) Box(Visible.Left, Visible.Top + Edge, Visible.Width, Visible.Height - Edge * 2) else Box(Visible.Left, Visible.Top + 1, Visible.Width, Visible.Height - 2);
        Scroller.Update(Area, Content);
        val Gutter: Int = if (Content <= Area.Height) 0 else ToGuiPixels(if (Cards) Scrollbar.WIDTH + CARD_GAP else SCROLL_GUTTER);
        val Top: Int = Area.Top + (if (Cards) 0 else Edge / 2) - Scroller.Offset();
        val CellWidth: Int = (Area.Width - Edge * 2 - Gutter - Gap * (Columns - 1)) / Columns;
        Rows.forEachIndexed {
            Index: Int, Row: SettingRow ->
            Row.Bounds = Box(Area.Left + Edge + (CellWidth + Gap) * (Index % Columns), Top + RowHeight * (Index / Columns), CellWidth, RowHeight - Gap);
            Place(Row, Opacity);
        };
    }


    private fun Place(Row: SettingRow, Opacity: Float) {
        val Start: Int = RenderUtil.ToRealPixels(Row.Bounds.Left.toDouble()) + LabelWidth(Row);
        val Right: Int = RenderUtil.ToRealPixels(Row.Bounds.Right.toDouble()) - if (Cards) RenderUtil.ScalePixels(CARD_PADDING) else 0;
        val Width: Int = Row.Width?.invoke() ?: (Right - Start);
        val Left: Int = Right - Width;
        val Height: Int = RenderUtil.ScalePixels(Row.Height);
        Row.Control.SetBounds(Left, RenderUtil.ToRealPixels(Row.Bounds.Top + Row.Bounds.Height / 2.0) - Height / 2, Width, Height);
        Row.Control.Opacity = Opacity;
    }


    private fun LabelWidth(Target: SettingRow): Int {
        val Scale: Float = RenderUtil.TextScale();
        if (Target.Width != null) return 0;
        val Widest: Int = Rows.filter {
            Row: SettingRow -> Row.Width == null;
        }.maxOfOrNull {
            Row: SettingRow -> RenderUtil.TextWidth(Row.Label, Scale);
        } ?: 0;
        return Widest + RenderUtil.ScalePixels(LABEL_GAP);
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
