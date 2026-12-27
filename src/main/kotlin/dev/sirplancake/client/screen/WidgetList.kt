package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.HintIconWidget;
import dev.sirplancake.client.screen.widget.ModuleWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

class WidgetList(private val Sections: Map<String, List<SettingRow>>, private val Columns: Int, private val Cards: Boolean = false) {
    companion object {
        private const val INSET: Int = 14;
        private const val GAP: Int = 12;
        private const val STEP: Int = 96;
        private const val RADIUS: Int = 10;
        private const val TILE_HEIGHT: Int = 50;
        private const val TILE_PADDING: Int = 12;
        private const val SECTION_GAP: Int = 12;
        private const val HEADING_HEIGHT: Int = 28;
        private const val HEADING_CENTER: Int = 10;
        private const val HEADING_SHRINK: Float = 0.9f;
        private const val LABEL_SHRINK: Float = 0.9f;
        private const val LABEL_GAP: Int = 20;
        private const val LABEL_MARGIN: Int = 6;
        private const val SMALLEST_LABEL: Float = 0.5f;
    }

    private val Rows: List<SettingRow> = Sections.values.flatten();
    private var Area: Box = Box(0, 0, 0, 0);
    private var Dragging: BaseWidget? = null;
    private val Scroller: Scrollbar = Scrollbar(0);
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
        Scroller.Scroll(-(Amount * ToGuiPixels(STEP)).roundToInt());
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
        Rows.forEach {
            Row: SettingRow -> Row.Bounds.DrawSection(Graphics, Opacity, Fill = ThemeUtil.CARD, Radius = RADIUS);
        };
        RenderUtil.BeginHighResolution(Graphics);
        Sections.forEach {
            Section: Map.Entry<String, List<SettingRow>> -> DrawHeading(Graphics, Section.key, Section.value, Opacity);
        };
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
        val Hint: String? = if (Open == null) IconHint(MouseX.toDouble(), MouseY.toDouble()) else null;
        Tooltip.Draw(Graphics, Hint, X, Y);
    }

    private fun DrawHeading(Graphics: GuiGraphicsExtractor, Title: String, Below: List<SettingRow>, Opacity: Float) {
        val First: Box = Below.firstOrNull()?.Bounds ?: return;
        val Scale: Float = RenderUtil.TextScale() * HEADING_SHRINK;
        val CenterY: Int = RenderUtil.ToRealPixels((First.Top - HeadingHeight(Title)).toDouble()) + RenderUtil.ScalePixels(HEADING_CENTER);
        RenderUtil.Text(Graphics, Title, RenderUtil.ToRealPixels(First.Left.toDouble()), CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opacity), Scale);
    }

    private fun DrawRow(Graphics: GuiGraphicsExtractor, Row: SettingRow, MouseX: Int, MouseY: Int, Opacity: Float) {
        val Padding: Int = RenderUtil.ScalePixels(if (Cards) ModuleWidget.PADDING else TILE_PADDING);
        val CenterY: Int = if (Cards) Row.Control.Y + Padding + RenderUtil.ScalePixels(ModuleWidget.TITLE_HEIGHT) / 2 else RenderUtil.ToRealPixels(Row.Bounds.Top + Row.Bounds.Height / 2.0);
        val Left: Int = RenderUtil.ToRealPixels(Row.Bounds.Left.toDouble()) + Padding;
        val Right: Int = if (Cards) Row.Control.X + Row.Control.Width else Row.Control.X;
        val Scale: Float = LabelScale(Row, Left, Right);
        RenderUtil.Text(Graphics, Row.Label, Left, CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale);
        HintIconWidget.RenderAll(Graphics, Row.Icons, Right, CenterY, MouseX, MouseY, Opacity);
        Row.Control.Render(Graphics, MouseX, MouseY);
    }

    private fun LabelScale(): Float {
        return RenderUtil.TextScale() * if (Cards) 1.0f else LABEL_SHRINK;
    }

    private fun LabelScale(Row: SettingRow, Left: Int, Right: Int): Float {
        val Scale: Float = LabelScale();
        val Room: Int = HintIconWidget.LeftOf(Right, Row.Icons.size) - RenderUtil.ScalePixels(LABEL_MARGIN) - Left;
        return Scale * (Room.toFloat() / RenderUtil.TextWidth(Row.Label, Scale)).coerceIn(SMALLEST_LABEL, 1.0f);
    }

    private fun IconHint(PointX: Double, PointY: Double): String? {
        if (!Area.Contains(PointX, PointY)) return null;
        val X: Int = RenderUtil.ToRealPixels(PointX);
        val Y: Int = RenderUtil.ToRealPixels(PointY);
        return Rows.flatMap {
            Row: SettingRow -> Row.Icons;
        }.firstOrNull {
            Icon: HintIconWidget -> Icon.IsOver(X, Y);
        }?.Hint;
    }

    private fun HoverCursor(PointX: Double, PointY: Double): CursorType? {
        if (Overlay() != null) return null;
        if (Scroller.Over(PointX, PointY)) return CursorTypes.POINTING_HAND;
        return WidgetAt(PointX, PointY)?.Cursor(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    private fun Layout(Visible: Box, Opacity: Float) {
        val Inset: Int = ToGuiPixels(INSET);
        val Gap: Int = ToGuiPixels(GAP);
        val RowHeight: Int = ToGuiPixels(if (Cards) ModuleWidget.HEIGHT else TILE_HEIGHT) + Gap;
        val Between: Int = ToGuiPixels(SECTION_GAP);
        val Content: Int = Sections.entries.sumOf {
            Section: Map.Entry<String, List<SettingRow>> -> HeadingHeight(Section.key) + RowHeight * Lines(Section.value) + Between;
        } - Between - Gap;
        val Track: Box = Box(Visible.Left, Visible.Top + Inset, Visible.Width, Visible.Height - Inset * 2);
        val Left: Int = Visible.Left + Inset;
        val Right: Int = Visible.Right - if (Content <= Track.Height) Inset else ToGuiPixels(INSET * 2 + Scrollbar.WIDTH);
        Area = Track;
        Scroller.Update(Track, Content, Right);
        var Top: Int = Track.Top - Scroller.Offset();
        Sections.forEach {
            Section: Map.Entry<String, List<SettingRow>> ->
            Top += HeadingHeight(Section.key);
            Section.value.forEachIndexed {
                Index: Int, Row: SettingRow ->
                val Column: Int = Index % Columns;
                val Start: Int = Left + (Right - Left + Gap) * Column / Columns;
                val End: Int = Left + (Right - Left + Gap) * (Column + 1) / Columns - Gap;
                Row.Bounds = Box(Start, Top + RowHeight * (Index / Columns), End - Start, RowHeight - Gap);
                Place(Row, Opacity);
            };
            Top += RowHeight * Lines(Section.value) + Between;
        };
    }

    private fun HeadingHeight(Title: String): Int {
        return if (Title.isEmpty()) 0 else ToGuiPixels(HEADING_HEIGHT);
    }

    private fun Lines(Section: List<SettingRow>): Int {
        return (Section.size + Columns - 1) / Columns;
    }

    private fun Place(Row: SettingRow, Opacity: Float) {
        val Height: Int = RenderUtil.ScalePixels(Row.Height);
        val Corner: Int = if (Cards) 0 else (RenderUtil.ToRealPixels(Row.Bounds.Height.toDouble()) - Height) / 2;
        val Start: Int = RenderUtil.ToRealPixels(Row.Bounds.Left.toDouble()) + LabelWidth(Row);
        val Right: Int = RenderUtil.ToRealPixels(Row.Bounds.Right.toDouble()) - Corner;
        val Width: Int = Row.Width?.invoke() ?: (Right - Start);
        val Left: Int = Right - Width;
        Row.Control.SetBounds(Left, RenderUtil.ToRealPixels(Row.Bounds.Top + Row.Bounds.Height / 2.0) - Height / 2, Width, Height);
        Row.Control.Opacity = Opacity;
        Row.Control.Fill = ThemeUtil.SURFACE;
    }

    private fun LabelWidth(Target: SettingRow): Int {
        val Scale: Float = LabelScale();
        if (Cards || Target.Width != null) return 0;
        val Widest: Int = Rows.filter {
            Row: SettingRow -> Row.Width == null;
        }.maxOfOrNull {
            Row: SettingRow -> RenderUtil.TextWidth(Row.Label, Scale);
        } ?: 0;
        return RenderUtil.ScalePixels(TILE_PADDING) + Widest + RenderUtil.ScalePixels(LABEL_GAP);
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
