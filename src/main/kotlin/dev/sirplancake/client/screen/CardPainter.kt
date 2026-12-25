package dev.sirplancake.client.screen;

import dev.sirplancake.client.screen.profile.WorthModal;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import kotlin.math.roundToInt;

open class CardPainter(protected val Graphics: GuiGraphicsExtractor, private val Left: Int, private val Top: Int, val Width: Int, val Height: Int, protected val Opacity: Float, private val MouseX: Int, private val MouseY: Int) {
    companion object {
        const val GAP: Int = 10;
        const val PADDING: Int = 14;
        const val SMALL: Float = 0.8f;
        private const val HEADING_HEIGHT: Int = 36;
        protected const val RADIUS: Int = 6;
        private const val MARKER_WIDTH: Int = 4;
        private const val MARKER_HEIGHT: Int = 16;
        private const val ICON_SIZE: Int = 28;
        private const val ELLIPSIS: String = "...";
    }

    protected val Unit: Float = RenderUtil.TextScale() / 2.0f;
    var Hint: List<String>? = null
        protected set;
    var Picked: (() -> WorthModal?)? = null
        protected set;

    fun Text(Shown: String, X: Int, CenterY: Int, Color: Int = ThemeUtil.FOREGROUND, Size: Float = 1.0f) {
        val Scale: Float = RenderUtil.TextScale() * Size;
        RenderUtil.Text(Graphics, Shown, RealX(X), RealY(CenterY) - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(Color, Opacity), Scale);
    }

    fun TextRight(Shown: String, Right: Int, CenterY: Int, Color: Int = ThemeUtil.FOREGROUND, Size: Float = 1.0f) {
        Text(Shown, Right - TextWidth(Shown, Size), CenterY, Color, Size);
    }

    fun TextMiddle(Shown: String, Middle: Int, CenterY: Int, Color: Int = ThemeUtil.FOREGROUND, Size: Float = 1.0f) {
        Text(Shown, Middle - TextWidth(Shown, Size) / 2, CenterY, Color, Size);
    }

    fun TextWidth(Shown: String, Size: Float = 1.0f): Int {
        return (RenderUtil.TextWidth(Shown, RenderUtil.TextScale() * Size) / Unit).roundToInt();
    }

    fun Fit(Shown: String, Space: Int, Size: Float = 1.0f): String {
        if (TextWidth(Shown, Size) <= Space) return Shown;
        val Kept: Int = (Shown.length downTo 1).firstOrNull {
            Length: Int -> TextWidth(Shown.take(Length).trimEnd() + ELLIPSIS, Size) <= Space;
        } ?: 0;
        return Shown.take(Kept).trimEnd() + ELLIPSIS;
    }

    fun Card(X: Int, Y: Int, CardWidth: Int, Height: Int, Border: Int = ThemeUtil.BORDER, Color: Int = ThemeUtil.CARD) {
        RenderUtil.RoundedBox(Graphics, RealX(X), RealY(Y), RealX(X + CardWidth), RealY(Y + Height), RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(Border, Opacity), RenderUtil.WithAlpha(Color, Opacity));
    }

    fun Button(X: Int, Y: Int, ButtonWidth: Int, Height: Int, Selected: Boolean, Press: () -> kotlin.Unit) {
        val Over: Boolean = Hovered(X, Y, ButtonWidth, Height);
        val Border: Int = if (Over) ThemeUtil.HOVER_BORDER else ThemeUtil.BORDER;
        Card(X, Y, ButtonWidth, Height, if (Selected) ThemeUtil.ACCENT else Border, if (Selected || Over) ThemeUtil.HOVER_SURFACE else ThemeUtil.CARD);
        if (Over) Picked = {
            Press();
            null;
        };
    }

    fun Message(Shown: String): Int {
        Text(Shown, (Width - TextWidth(Shown)) / 2, Height / 2, ThemeUtil.MUTED_FOREGROUND);
        return Height;
    }

    fun Fill(X: Int, Y: Int, FillWidth: Int, Height: Int, Radius: Int, Color: Int) {
        RenderUtil.RoundedFill(Graphics, RealX(X), RealY(Y), RealX(X + FillWidth), RealY(Y + Height), RenderUtil.ScalePixels(Radius), RenderUtil.WithAlpha(Color, Opacity));
    }

    fun Heading(Shown: String, Y: Int): Int {
        val CenterY: Int = Y + HEADING_HEIGHT / 2;
        Fill(0, CenterY - MARKER_HEIGHT / 2, MARKER_WIDTH, MARKER_HEIGHT, MARKER_WIDTH / 2, ThemeUtil.RING);
        Text(Shown, MARKER_WIDTH + GAP, CenterY);
        return Y + HEADING_HEIGHT;
    }

    fun <T> Grid(Values: List<T>, Columns: Int, Height: Int, Y: Int, DrawCell: (T, Int, Int, Int) -> kotlin.Unit): Int {
        Values.forEachIndexed {
            Index: Int, Value: T ->
            val Column: Int = Index % Columns;
            val CellLeft: Int = (Width + GAP) * Column / Columns;
            DrawCell(Value, CellLeft, Y + (Height + GAP) * (Index / Columns), (Width + GAP) * (Column + 1) / Columns - GAP - CellLeft);
        };
        return Y + (Height + GAP) * ((Values.size + Columns - 1) / Columns);
    }

    fun Item(Stack: ItemStack, X: Int, Y: Int, Size: Int = ICON_SIZE) {
        RenderUtil.Item(Graphics, Stack, RealX(X), RealY(Y), RenderUtil.ScalePixels(Size), Opacity);
    }

    fun Place(Widget: BaseWidget, X: Int, Y: Int, WidgetWidth: Int, Height: Int) {
        Widget.SetBounds(RealX(X), RealY(Y), RealX(X + WidgetWidth) - RealX(X), RealY(Y + Height) - RealY(Y));
        Widget.Opacity = Opacity;
        Widget.Render(Graphics, MouseX, MouseY);
    }

    fun Explain(X: Int, Y: Int, AreaWidth: Int, Height: Int, Rows: () -> List<String>) {
        if (Hovered(X, Y, AreaWidth, Height)) Hint = Rows();
    }

    protected fun Hovered(X: Int, Y: Int, AreaWidth: Int, Height: Int): Boolean {
        return MouseX >= RealX(X) && MouseX < RealX(X + AreaWidth) && MouseY >= RealY(Y) && MouseY < RealY(Y + Height);
    }

    protected fun RealX(X: Int): Int {
        return Left + (X * Unit).roundToInt();
    }

    protected fun RealY(Y: Int): Int {
        return Top + (Y * Unit).roundToInt();
    }
}
