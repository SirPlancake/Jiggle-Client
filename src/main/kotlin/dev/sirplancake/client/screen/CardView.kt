package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.PlasmaUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.MenuItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import kotlin.math.ceil;
import kotlin.math.roundToInt;

abstract class CardView {
    companion object {
        const val EDGE: Int = 14;
        const val BAR_HEIGHT: Int = 48;
        const val SEARCH_ICON: Int = 20;
        const val AWAY: Int = -1;
        const val LOADING: String = "Loading...";
        private const val CANVAS_WIDTH: Int = 990;
        private const val CANVAS_HEIGHT: Int = 576;
        private const val SIDEBAR_WIDTH: Int = 234;
        private const val GUTTER: Int = 6;
        private const val TITLE_GROWTH: Float = 1.4f;
        private const val CLOSE_ICON: Int = 28;
        private const val SCROLL_STEP: Int = 60;
        private const val OTHER_ICON: String = "grid";
    }

    protected val Motion: ScreenMotion = ScreenMotion();
    protected val Tooltip: MenuTooltip = MenuTooltip();
    private val CloseHover: Transition = Transition();
    private val Rows: MutableMap<String, SidebarItem> = mutableMapOf();
    protected var Sidebar: Box = Box(0, 0, 0, 0);
    protected var Content: Box = Box(0, 0, 0, 0);
    protected var Search: Box = Box(0, 0, 0, 0);
    private var Close: Box = Box(0, 0, 0, 0);
    protected var Scroller: Scrollbar = Scrollbar();
    private var ContentHeight: Int = 0;
    protected var Aimed: Int? = null;

    fun OverClose(MouseX: Double, MouseY: Double): Boolean {
        return Close.Contains(MouseX, MouseY);
    }

    fun Release() {
        Scroller.Release();
    }

    fun Scroll(Distance: Double) {
        Scroller.Scroll(-(Distance * ToGuiPixels(SCROLL_STEP)).roundToInt());
    }

    protected fun Begin(Graphics: GuiGraphicsExtractor, Title: String?) {
        val Width: Int = Graphics.guiWidth();
        val Height: Int = Graphics.guiHeight();
        val Edge: Int = ToGuiPixels(EDGE);
        val BarHeight: Int = ToGuiPixels(BAR_HEIGHT);
        val CanvasWidth: Int = minOf(ToGuiPixels(CANVAS_WIDTH), Width);
        val CanvasHeight: Int = minOf(ToGuiPixels(CANVAS_HEIGHT), Height);
        val Canvas: Box = Box((Width - CanvasWidth) / 2, (Height - CanvasHeight) / 2, CanvasWidth, CanvasHeight);
        Sidebar = Box(Canvas.Left + Edge, Canvas.Top + Edge, ToGuiPixels(SIDEBAR_WIDTH), Canvas.Height - Edge * 2);
        val ContentLeft: Int = if (Title == null) Sidebar.Left else Sidebar.Right + Edge;
        Content = Box(ContentLeft, Sidebar.Top, Canvas.Right - Edge - ContentLeft, Sidebar.Height);
        Close = Box(Content.Right - Edge - BarHeight, Content.Top + Edge, BarHeight, BarHeight);
        Search = Box(Content.Left + Edge, Close.Top, Close.Left - Content.Left - Edge * 2, BarHeight);
        Motion.Update();
        Graphics.fill(0, 0, Width, Height, RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Motion.Opacity));
        Motion.Begin(Graphics, Width, Height);
        Canvas.Draw(Graphics, Motion.Opacity);
        Content.DrawSection(Graphics, Motion.Opacity);
        if (Title == null) return;
        Sidebar.DrawSection(Graphics, Motion.Opacity);
        DrawTitle(Graphics, Title, Box(Sidebar.Left + Edge, Search.Top, Sidebar.Width - Edge * 2, BarHeight));
    }

    protected fun DrawRow(Graphics: GuiGraphicsExtractor, Item: MenuItem, Name: String, Icon: String?, Bounds: Box, Centered: Boolean, MouseX: Int, MouseY: Int, Selected: Boolean = false, Light: Float = 0.0f): List<String>? {
        val Row: SidebarItem = Rows.getOrPut(Item.Name) {
            SidebarItem(Name, Icon ?: OTHER_ICON, Centered, Light);
        };
        Row.Bounds = Bounds;
        val Hovered: Boolean = Bounds.Contains(MouseX.toDouble(), MouseY.toDouble());
        Row.Draw(Graphics, Hovered, Selected, Motion.Opacity);
        if (!Hovered) return null;
        Aimed = Item.Slot;
        return Item.Hint;
    }

    protected fun DrawClose(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Hovered: Boolean = OverClose(MouseX.toDouble(), MouseY.toDouble());
        val Progress: Float = CloseHover.Toward(Hovered);
        Close.DrawSection(Graphics, Motion.Opacity, ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Progress, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Icon(Graphics, "x", Real(Close.Left), Real(Close.Top), Real(Close.Width), Real(Close.Height), CLOSE_ICON, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Motion.Opacity));
        RenderUtil.EndHighResolution(Graphics);
        if (Hovered) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    protected fun DrawMain(Graphics: GuiGraphicsExtractor, Main: Box, MouseX: Int, MouseY: Int, DrawContents: (CardPainter) -> Int): List<String>? {
        val Area: Box = Box(Main.Left, Main.Top + ToGuiPixels(EDGE) / 2, Main.Width, Main.Height - ToGuiPixels(EDGE) / 2 - 1);
        if (Area.Width <= 0 || Area.Height <= 0) return null;
        Scroller.Drag(MouseY.toDouble());
        Scroller.Update(Area, ContentHeight);
        val Inside: Boolean = Area.Contains(MouseX.toDouble(), MouseY.toDouble());
        val Painter: CardPainter = Paint(Graphics, Main, Scroller.Offset(), if (ContentHeight > Area.Height) RenderUtil.ScalePixels(GUTTER) else 0, if (Inside) MouseX else AWAY, if (Inside) MouseY else AWAY);
        Graphics.enableScissor(Area.Left, Area.Top, Area.Right, Area.Bottom);
        RenderUtil.BeginHighResolution(Graphics);
        val Used: Int = DrawContents(Painter);
        RenderUtil.EndHighResolution(Graphics);
        Graphics.disableScissor();
        ContentHeight = ceil((Used * RenderUtil.TextScale() / 2.0f + RenderUtil.ScalePixels(EDGE) * 2) / Minecraft.getInstance().window.guiScale).toInt() - (Main.Height - Area.Height);
        Scroller.Draw(Graphics, MouseX, MouseY, Motion.Opacity);
        return Painter.Hint;
    }

    protected fun Real(Value: Int): Int {
        return RenderUtil.ToRealPixels(Value.toDouble());
    }

    protected fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / Minecraft.getInstance().window.guiScale;
    }

    private fun DrawTitle(Graphics: GuiGraphicsExtractor, Title: String, Bar: Box) {
        val Scale: Float = RenderUtil.TextScale() * TITLE_GROWTH;
        val Shrink: Float = minOf(1.0f, Real(Bar.Width).toFloat() / RenderUtil.TextWidth(Title, Scale));
        RenderUtil.BeginHighResolution(Graphics);
        PlasmaUtil.CenteredText(Graphics, Minecraft.getInstance().font, Title, Real(Bar.Left) + Real(Bar.Width) / 2.0f, Real(Bar.Top) + Real(Bar.Height) / 2.0f, Motion.Opacity, Scale * Shrink);
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Paint(Graphics: GuiGraphicsExtractor, Area: Box, Down: Int, Gutter: Int, MouseX: Int, MouseY: Int): CardPainter {
        val Edge: Int = RenderUtil.ScalePixels(EDGE);
        val UnitSize: Float = RenderUtil.TextScale() / 2.0f;
        return CardPainter(Graphics, Real(Area.Left) + Edge, Real(Area.Top - Down) + Edge, ((Real(Area.Width) - Edge * 2 - Gutter) / UnitSize).toInt(), ((Real(Area.Height) - Edge * 2) / UnitSize).toInt(), Motion.Opacity, Real(MouseX), Real(MouseY));
    }
}
