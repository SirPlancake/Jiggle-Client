package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.SecretWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.PlasmaUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.Textures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

class SettingsPage(private val Title: String = "", Sections: Map<String, List<SettingRow>> = mapOf()) {
    companion object {
        private const val BAR_HEIGHT: Int = 48;
        private const val GAP: Int = 14;
        private const val HEADING_HEIGHT: Int = 40;
        private const val TEXT_INSET: Int = 20;
        private const val HEADING_RADIUS: Int = 6;
        private const val HEADING_FILL: Int = 0xFF1C1C21.toInt();
        private const val MARKER_WIDTH: Int = 4;
        private const val MARKER_HEIGHT: Int = 16;
        private const val MARKER_GAP: Int = 12;
        private const val TITLE_GROWTH: Float = 1.2f;
        private const val CLOSE_SIZE: Int = 28;
        private val KINDS: List<Class<out BaseWidget>> = listOf(SelectWidget::class.java, SwitchWidget::class.java, SliderWidget::class.java, InputWidget::class.java, SecretWidget::class.java, ColorWidget::class.java);
        private val CLOSE_ICON: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/x.png");
    }

    private val Headings: List<String> = Sections.keys.toList();
    private val Lists: List<WidgetList> = Sections.values.map {
        Rows: List<SettingRow> -> WidgetList(Rows.sortedBy {
            Row: SettingRow -> KINDS.indexOf(Row.Control.javaClass);
        });
    };
    private val CloseHover: Transition = Transition();
    private var Close: Box = Box(0, 0, 0, 0);
    private var PointerX: Double = 0.0;
    private var PointerY: Double = 0.0;

    fun OverClose(PointX: Double, PointY: Double): Boolean {
        return Overlaid() == null && Close.Contains(PointX, PointY);
    }

    fun Press(PointX: Double, PointY: Double) {
        val Open: WidgetList? = Overlaid();
        if (Open != null) {
            Open.Press(PointX, PointY);
            return;
        }
        Lists.forEach {
            Section: WidgetList -> if (Section.Contains(PointX, PointY)) Section.Press(PointX, PointY) else Section.Blur();
        };
    }

    fun Drag(PointX: Double, PointY: Double) {
        Lists.forEach {
            Section: WidgetList -> Section.Drag(PointX, PointY);
        };
    }

    fun Release() {
        Lists.forEach {
            Section: WidgetList -> Section.Release();
        };
    }

    fun Blur() {
        Lists.forEach {
            Section: WidgetList -> Section.Blur();
        };
    }

    fun Scroll(Amount: Double) {
        val Target: WidgetList? = Overlaid() ?: Lists.firstOrNull {
            Section: WidgetList -> Section.Contains(PointerX, PointerY);
        };
        Target?.Scroll(Amount);
    }

    fun Type(Text: String): Boolean {
        return Lists.any {
            Section: WidgetList -> Section.Type(Text);
        };
    }

    fun KeyPressed(Key: Int, Modifiers: Int): Boolean {
        return Lists.any {
            Section: WidgetList -> Section.KeyPressed(Key, Modifiers);
        };
    }

    fun CloseOverlay(): Boolean {
        return Lists.any {
            Section: WidgetList -> Section.CloseOverlay();
        };
    }

    fun Draw(Graphics: GuiGraphicsExtractor, Canvas: Box, MouseX: Int, MouseY: Int, Opacity: Float) {
        PointerX = MouseX.toDouble();
        PointerY = MouseY.toDouble();
        val Gap: Int = ToGuiPixels(GAP);
        val BarHeight: Int = ToGuiPixels(BAR_HEIGHT);
        val Content: Box = Box(Canvas.Left + Gap, Canvas.Top + Gap, Canvas.Width - Gap * 2, Canvas.Height - Gap * 2);
        Close = Box(Content.Right - Gap - BarHeight, Content.Top + Gap, BarHeight, BarHeight);
        val Bar: Box = Box(Content.Left + Gap, Close.Top, Close.Left - Content.Left - Gap * 2, BarHeight);
        val Main: Box = Box(Bar.Left, Bar.Bottom + Gap, Content.Width - Gap * 2, Content.Bottom - Bar.Bottom - Gap * 2);
        val Covered: Boolean = Overlaid() != null;
        val Hover: Float = CloseHover.Toward(Close.Contains(PointerX, PointerY) && !Covered);
        Canvas.Draw(Graphics, Opacity);
        Content.DrawSection(Graphics, Opacity, Fill = ThemeUtil.CARD);
        Bar.DrawSection(Graphics, Opacity);
        Close.DrawSection(Graphics, Opacity, ARGB.srgbLerp(Hover, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Hover, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        DrawTitle(Graphics, Bar, Opacity);
        DrawCloseIcon(Graphics, Opacity);
        DrawSections(Graphics, Main, Gap, MouseX, MouseY, Opacity);
        if (Hover > 0.5f) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    fun DrawOverlay(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Lists.forEach {
            Section: WidgetList -> Section.DrawOverlay(Graphics, MouseX, MouseY);
        };
    }

    private fun DrawSections(Graphics: GuiGraphicsExtractor, Main: Box, Gap: Int, MouseX: Int, MouseY: Int, Opacity: Float) {
        if (Lists.isEmpty()) return;
        val Open: WidgetList? = Overlaid();
        val Heading: Int = ToGuiPixels(HEADING_HEIGHT);
        val Width: Int = (Main.Width - Gap * (Lists.size - 1)) / Lists.size;
        Lists.forEachIndexed {
            Index: Int, Section: WidgetList ->
            val Frame: Box = Box(Main.Left + (Width + Gap) * Index, Main.Top, Width, Main.Height);
            val Blocked: Boolean = Open != null && Open != Section;
            Frame.DrawSection(Graphics, Opacity);
            val Header: Box = Box(Frame.Left + Gap, Frame.Top + Gap, Frame.Width - Gap * 2, Heading);
            Header.DrawSection(Graphics, Opacity, Fill = HEADING_FILL, Radius = HEADING_RADIUS);
            DrawHeading(Graphics, Headings[Index], Header, Opacity);
            Section.Draw(Graphics, Box(Frame.Left, Header.Bottom, Frame.Width, Frame.Bottom - Header.Bottom), if (Blocked) -1 else MouseX, if (Blocked) -1 else MouseY, Opacity);
        };
    }

    private fun DrawTitle(Graphics: GuiGraphicsExtractor, Bar: Box, Opacity: Float) {
        val Scale: Float = RenderUtil.TextScale() * TITLE_GROWTH;
        val Left: Int = RenderUtil.ToRealPixels(Bar.Left.toDouble()) + RenderUtil.ScalePixels(TEXT_INSET);
        val CenterY: Float = RenderUtil.ToRealPixels(Bar.Top + Bar.Height / 2.0).toFloat();
        RenderUtil.BeginHighResolution(Graphics);
        PlasmaUtil.CenteredText(Graphics, Minecraft.getInstance().font, Title, Left + RenderUtil.TextWidth(Title, Scale) / 2.0f, CenterY, Opacity, Scale);
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun DrawHeading(Graphics: GuiGraphicsExtractor, Text: String, Header: Box, Opacity: Float) {
        val Scale: Float = RenderUtil.TextScale();
        val Left: Int = RenderUtil.ToRealPixels(Header.Left.toDouble()) + RenderUtil.ScalePixels(TEXT_INSET);
        val CenterY: Int = RenderUtil.ToRealPixels(Header.Top + Header.Height / 2.0);
        val Width: Int = RenderUtil.ScalePixels(MARKER_WIDTH);
        val Height: Int = RenderUtil.ScalePixels(MARKER_HEIGHT);
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.RoundedFill(Graphics, Left, CenterY - Height / 2, Left + Width, CenterY + Height / 2, Width / 2, RenderUtil.WithAlpha(ThemeUtil.RING, Opacity));
        RenderUtil.Text(Graphics, Text, Left + Width + RenderUtil.ScalePixels(MARKER_GAP), CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale);
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun DrawCloseIcon(Graphics: GuiGraphicsExtractor, Opacity: Float) {
        val Scaled: Int = RenderUtil.ScalePixels(CLOSE_SIZE);
        val Size: Int = Scaled + (RenderUtil.ToRealPixels(Close.Height.toDouble()) - Scaled) % 2;
        val Left: Int = RenderUtil.ToRealPixels(Close.Left + Close.Width / 2.0) - Size / 2;
        val Top: Int = RenderUtil.ToRealPixels(Close.Top + Close.Height / 2.0) - Size / 2;
        RenderUtil.BeginHighResolution(Graphics);
        Textures.Draw(Graphics, CLOSE_ICON, Left, Top, 0.0f, 0.0f, Size, Size, Size, Size, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Overlaid(): WidgetList? {
        return Lists.firstOrNull {
            Section: WidgetList -> Section.HasOverlay();
        };
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / Minecraft.getInstance().window.guiScale;
    }
}
