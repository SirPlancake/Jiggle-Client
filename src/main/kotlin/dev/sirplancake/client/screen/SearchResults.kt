package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

class SearchResults {
    companion object {
        private const val INSET: Int = 14;
        private const val ROW_HEIGHT: Int = 48;
        private const val ROW_GAP: Int = 7;
        private const val SCROLLBAR_GAP: Int = 10;
    }

    private var Rows: List<ModuleRow> = listOf();
    private var Area: Box = Box(0, 0, 0, 0);
    private var Scroller: Scrollbar = Scrollbar(INSET, 0);

    fun Show(Next: List<ModuleRow>) {
        Rows = Next;
        Scroller = Scrollbar(INSET, 0);
    }

    fun IsEmpty(): Boolean {
        return Rows.isEmpty();
    }

    fun RowAt(PointX: Double, PointY: Double): ModuleRow? {
        if (!Area.Contains(PointX, PointY) || Scroller.Over(PointX, PointY)) return null;
        return Rows.firstOrNull {
            Row: ModuleRow -> Row.Bounds.Contains(PointX, PointY);
        };
    }

    fun Press(PointX: Double, PointY: Double): Boolean {
        return !IsEmpty() && Scroller.Press(PointX, PointY);
    }

    fun Drag(PointY: Double) {
        Scroller.Drag(PointY);
    }

    fun Release() {
        Scroller.Release();
    }

    fun Scroll(Amount: Double) {
        Scroller.Scroll(-(Amount * ToGuiPixels(ROW_HEIGHT)).roundToInt());
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Visible: Box, MouseX: Int, MouseY: Int, Opacity: Float) {
        if (IsEmpty()) return;
        Layout(Visible);
        val Inside: Boolean = Area.Contains(MouseX.toDouble(), MouseY.toDouble());
        Graphics.enableScissor(Area.Left, Area.Top, Area.Right, Area.Bottom);
        Rows.forEach {
            Row: ModuleRow -> Row.Draw(Graphics, if (Inside) MouseX else -1, if (Inside) MouseY else -1, Opacity);
        };
        Graphics.disableScissor();
        Scroller.Draw(Graphics, MouseX, MouseY, Opacity);
        val Cursor: CursorType? = if (Scroller.Over(MouseX.toDouble(), MouseY.toDouble())) CursorTypes.POINTING_HAND else RowAt(MouseX.toDouble(), MouseY.toDouble())?.Cursor(MouseX.toDouble(), MouseY.toDouble());
        if (Cursor != null) Graphics.requestCursor(Cursor);
    }

    private fun Layout(Visible: Box) {
        val Edge: Int = ToGuiPixels(INSET);
        val Height: Int = ToGuiPixels(ROW_HEIGHT);
        val Pitch: Int = Height + ToGuiPixels(ROW_GAP);
        val Content: Int = Pitch * Rows.size - ToGuiPixels(ROW_GAP);
        Area = Box(Visible.Left, Visible.Top + Edge, Visible.Width, Visible.Height - Edge * 2);
        Scroller.Update(Area, Content);
        val Gutter: Int = if (Content <= Area.Height) 0 else ToGuiPixels(Scrollbar.WIDTH + SCROLLBAR_GAP);
        val Top: Int = Area.Top - Scroller.Offset();
        Rows.forEachIndexed {
            Index: Int, Row: ModuleRow -> Row.Bounds = Box(Area.Left + Edge, Top + Pitch * Index, Area.Width - Edge * 2 - Gutter, Height);
        };
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / Minecraft.getInstance().window.guiScale;
    }
}
