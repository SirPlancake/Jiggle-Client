package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.sirplancake.client.screen.widget.SegmentedWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class TabPanel(Tabs: Map<String, WidgetList>) {
    companion object {
        private const val GAP: Int = 14;
        private const val EMPTY_TEXT: String = "There are no modules here yet.";
    }

    private val Lists: List<WidgetList> = Tabs.values.toList();
    private val Bar: SegmentedWidget = SegmentedWidget(Tabs.keys.toList(), Tabs.keys.first());

    fun HasOverlay(): Boolean {
        return Current().HasOverlay();
    }

    fun Press(PointX: Double, PointY: Double) {
        if (!Current().HasOverlay() && Bar.MouseClicked(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY))) {
            Blur();
            return;
        }
        Current().Press(PointX, PointY);
    }

    fun Drag(PointX: Double, PointY: Double) {
        Current().Drag(PointX, PointY);
    }

    fun Release() {
        Current().Release();
    }

    fun Blur() {
        Lists.forEach {
            Tab: WidgetList -> Tab.Blur();
        };
    }

    fun Scroll(Amount: Double) {
        Current().Scroll(Amount);
    }

    fun Type(Text: String): Boolean {
        return Current().Type(Text);
    }

    fun KeyPressed(Key: Int, Modifiers: Int): Boolean {
        return Current().KeyPressed(Key, Modifiers);
    }

    fun CloseOverlay(): Boolean {
        return Current().CloseOverlay();
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Visible: Box, MouseX: Int, MouseY: Int, Opacity: Float) {
        val Gap: Int = ToGuiPixels(GAP);
        val BarHeight: Int = ToGuiPixels(SegmentedWidget.HEIGHT);
        val X: Int = RenderUtil.ToRealPixels(MouseX.toDouble());
        val Y: Int = RenderUtil.ToRealPixels(MouseY.toDouble());
        val BarLeft: Int = RenderUtil.ToRealPixels((Visible.Left + Gap).toDouble());
        val BarTop: Int = RenderUtil.ToRealPixels((Visible.Top + Gap).toDouble());
        Bar.SetBounds(BarLeft, BarTop, RenderUtil.ToRealPixels((Visible.Right - Gap).toDouble()) - BarLeft, RenderUtil.ToRealPixels((Visible.Top + Gap + BarHeight).toDouble()) - BarTop);
        Bar.Opacity = Opacity;
        val Covered: Boolean = Current().HasOverlay();
        RenderUtil.BeginHighResolution(Graphics);
        Bar.Render(Graphics, if (Covered) -1 else X, if (Covered) -1 else Y);
        RenderUtil.EndHighResolution(Graphics);
        val Cursor: CursorType? = if (Covered) null else Bar.Cursor(X, Y);
        if (Cursor != null) Graphics.requestCursor(Cursor);
        val Offset: Int = Gap + BarHeight;
        val Below: Box = Box(Visible.Left, Visible.Top + Offset, Visible.Width, Visible.Height - Offset);
        if (Current().IsEmpty()) DrawEmptyText(Graphics, Below, Opacity) else Current().Draw(Graphics, Below, MouseX, MouseY, Opacity);
    }

    private fun DrawEmptyText(Graphics: GuiGraphicsExtractor, Below: Box, Opacity: Float) {
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.CenteredText(Graphics, Minecraft.getInstance().font, EMPTY_TEXT, RenderUtil.ToRealPixels(Below.Left + Below.Width / 2.0).toFloat(), RenderUtil.ToRealPixels(Below.Top + Below.Height / 2.0).toFloat(), RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    fun DrawOverlay(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Current().DrawOverlay(Graphics, MouseX, MouseY);
    }

    private fun Current(): WidgetList {
        return Lists[Bar.Selected()];
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / Minecraft.getInstance().window.guiScale;
    }
}
