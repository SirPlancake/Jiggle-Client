package dev.sirplancake.client.screen.profile;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.profile.WorthItem;
import dev.sirplancake.client.profile.WorthPart;
import dev.sirplancake.client.screen.Box;
import dev.sirplancake.client.screen.ScreenMotion;
import dev.sirplancake.client.screen.Scrollbar;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import kotlin.math.roundToInt;

class WorthModal(private val Item: WorthItem, private val Place: String, private val Figure: PlayerFigure) {
    companion object {
        private const val WIDTH: Int = 600;
        private const val GAP: Int = 14;
        private const val BAR_HEIGHT: Int = 48;
        private const val LIST_LIMIT: Int = 330;
        private const val ROW_HEIGHT: Int = 44;
        private const val ROW_NAME: Int = 12;
        private const val ROW_BAR: Int = 33;
        private const val GUTTER: Int = 6;
        private const val ICON_SIZE: Int = 28;
        private const val ICON_SPACE: Int = 40;
        private const val CLOSE_SIZE: Int = 28;
        private const val SCROLL_STEP: Int = 60;
        private const val CENTER: Int = BAR_HEIGHT / 2;
    }

    private val Icon: ItemStack = if (Item.Icon.isEmpty) ProfileIcons.Of(Place) else Item.Icon;
    private val Motion: ScreenMotion = ScreenMotion();
    private val CloseHover: Transition = Transition();
    private val Scroller: Scrollbar = Scrollbar();
    private val ListHeight: Int = (ROW_HEIGHT + ProfilePainter.GAP) * Item.Parts.size - ProfilePainter.GAP + GAP * 2;
    private var Canvas: Box = Box(0, 0, 0, 0);
    private var Close: Box = Box(0, 0, 0, 0);

    fun Closed(): Boolean {
        return Motion.Closed();
    }

    fun Dismiss() {
        Motion.Close();
    }

    fun Press(PointX: Double, PointY: Double) {
        if (Scroller.Press(PointX, PointY)) return;
        if (!Canvas.Contains(PointX, PointY) || Close.Contains(PointX, PointY)) Dismiss();
    }

    fun Drag(PointY: Double) {
        Scroller.Drag(PointY);
    }

    fun Release() {
        Scroller.Release();
    }

    fun Scroll(Amount: Double) {
        Scroller.Scroll(-(Amount * ToGuiPixels(SCROLL_STEP)).roundToInt());
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Width: Int, Height: Int, MouseX: Int, MouseY: Int) {
        Motion.Update();
        Graphics.nextStratum();
        Graphics.fill(0, 0, Width, Height, RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Motion.Opacity));
        Motion.Begin(Graphics, Width, Height);
        val Gap: Int = ToGuiPixels(GAP);
        val BarHeight: Int = ToGuiPixels(BAR_HEIGHT);
        val MainHeight: Int = ToGuiPixels(minOf(ListHeight, LIST_LIMIT));
        val CanvasWidth: Int = minOf(ToGuiPixels(WIDTH), Width);
        val CanvasHeight: Int = MainHeight + BarHeight * 2 + Gap * 6;
        Canvas = Box((Width - CanvasWidth) / 2, (Height - CanvasHeight) / 2, CanvasWidth, CanvasHeight);
        val Content: Box = Box(Canvas.Left + Gap, Canvas.Top + Gap, CanvasWidth - Gap * 2, CanvasHeight - Gap * 2);
        Close = Box(Content.Right - Gap - BarHeight, Content.Top + Gap, BarHeight, BarHeight);
        val Bar: Box = Box(Content.Left + Gap, Close.Top, Close.Left - Content.Left - Gap * 2, BarHeight);
        val Main: Box = Box(Bar.Left, Bar.Bottom + Gap, Content.Width - Gap * 2, MainHeight);
        val Footer: Box = Box(Main.Left, Main.Bottom + Gap, Main.Width, BarHeight);
        Canvas.Draw(Graphics, Motion.Opacity);
        Content.DrawSection(Graphics, Motion.Opacity, Fill = ThemeUtil.CARD);
        Bar.DrawSection(Graphics, Motion.Opacity);
        Main.DrawSection(Graphics, Motion.Opacity);
        Footer.DrawSection(Graphics, Motion.Opacity);
        DrawTitle(Graphics, Bar);
        DrawClose(Graphics, MouseX.toDouble(), MouseY.toDouble());
        DrawParts(Graphics, Main, MouseX, MouseY);
        DrawTotal(Graphics, Footer);
        Motion.End(Graphics);
    }

    private fun DrawTitle(Graphics: GuiGraphicsExtractor, Bar: Box) {
        RenderUtil.BeginHighResolution(Graphics);
        val Painter: ProfilePainter = Paint(Graphics, Bar, 0, 0);
        val PlaceWidth: Int = Painter.TextWidth(Place, ProfilePainter.SMALL);
        Painter.Item(Icon, 0, CENTER - ICON_SIZE / 2, ICON_SIZE);
        Painter.Text(Painter.Fit(Item.Name, Painter.Width - ICON_SPACE - PlaceWidth - GAP), ICON_SPACE, CENTER);
        Painter.TextRight(Place, Painter.Width, CENTER, ThemeUtil.MUTED_FOREGROUND, ProfilePainter.SMALL);
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun DrawClose(Graphics: GuiGraphicsExtractor, PointX: Double, PointY: Double) {
        val Hovered: Boolean = Close.Contains(PointX, PointY);
        val Progress: Float = CloseHover.Toward(Hovered);
        Close.DrawSection(Graphics, Motion.Opacity, ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Progress, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Icon(Graphics, "x", Real(Close.Left), Real(Close.Top), Real(Close.Width), Real(Close.Height), CLOSE_SIZE, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Motion.Opacity));
        RenderUtil.EndHighResolution(Graphics);
        if (Hovered) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    private fun DrawParts(Graphics: GuiGraphicsExtractor, Main: Box, MouseX: Int, MouseY: Int) {
        val Area: Box = Box(Main.Left, Main.Top + 1, Main.Width, Main.Height - 2);
        val Scrolls: Boolean = ListHeight > LIST_LIMIT;
        Scroller.Update(Area, if (Scrolls) ToGuiPixels(ListHeight) - 2 else 0);
        Graphics.enableScissor(Area.Left, Area.Top, Area.Right, Area.Bottom);
        RenderUtil.BeginHighResolution(Graphics);
        val Painter: ProfilePainter = Paint(Graphics, Main, RenderUtil.ScalePixels(GAP) - Real(Scroller.Offset()), if (Scrolls) GUTTER else 0);
        Painter.Grid(Item.Parts, 1, ROW_HEIGHT, 0) {
            Part: WorthPart, X: Int, Y: Int, Width: Int -> DrawPart(Painter, Part, X, Y, Width);
        };
        RenderUtil.EndHighResolution(Graphics);
        Graphics.disableScissor();
        Scroller.Draw(Graphics, MouseX, MouseY, Motion.Opacity);
        if (Scroller.Over(MouseX.toDouble(), MouseY.toDouble())) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    private fun DrawPart(Painter: ProfilePainter, Part: WorthPart, X: Int, Y: Int, Width: Int) {
        val Right: Int = X + Width;
        val Share: Double = Part.Value / Item.Each;
        val Value: String = NumberUtil.Short(Part.Value);
        Painter.Text(Painter.Fit(Part.Name, Width - Painter.TextWidth(Value) - GAP), X, Y + ROW_NAME);
        Painter.TextRight(Value, Right, Y + ROW_NAME, ProfilePainter.GOLD);
        Painter.Share(X, Y + ROW_BAR, Width - Painter.TextWidth("100.0%", ProfilePainter.SMALL) - GAP, Share);
        Painter.TextRight(NumberUtil.Decimal(Share * 100.0, 1) + "%", Right, Y + ROW_BAR, ThemeUtil.MUTED_FOREGROUND, ProfilePainter.SMALL);
    }

    private fun DrawTotal(Graphics: GuiGraphicsExtractor, Footer: Box) {
        val Label: String = "Estimated Value" + (if (Item.Count > 1) " §7(" + NumberUtil.Whole(Item.Count.toDouble()) + " x " + NumberUtil.Short(Item.Each) + ")" else "");
        RenderUtil.BeginHighResolution(Graphics);
        val Painter: ProfilePainter = Paint(Graphics, Footer, 0, 0);
        Painter.Text(Label, 0, CENTER);
        Painter.TextRight(NumberUtil.Short(Item.Value), Painter.Width, CENTER, ProfilePainter.GOLD);
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Paint(Graphics: GuiGraphicsExtractor, Space: Box, Down: Int, Gutter: Int): ProfilePainter {
        val Padding: Int = RenderUtil.ScalePixels(GAP);
        val Width: Int = ((Real(Space.Width) - Padding * 2) / (RenderUtil.TextScale() / 2.0f)).toInt() - Gutter;
        return ProfilePainter(Graphics, Real(Space.Left) + Padding, Real(Space.Top) + Down, Width, 0, Motion.Opacity, Figure, -1, -1);
    }

    private fun Real(Value: Int): Int {
        return RenderUtil.ToRealPixels(Value.toDouble());
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / Minecraft.getInstance().window.guiScale;
    }
}
