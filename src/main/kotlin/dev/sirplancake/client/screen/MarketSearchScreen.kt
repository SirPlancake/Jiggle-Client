package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.module.misc.other.MarketPlace;
import dev.sirplancake.client.module.misc.other.AuctionBazaarModule;
import dev.sirplancake.client.profile.Good;
import dev.sirplancake.client.profile.Market;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.StepperWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.JiggleScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

class MarketSearchScreen(private val Place: MarketPlace, Earlier: String, private val Answer: (String?) -> Unit) : JiggleScreen(Component.literal("Search the " + Place.Name)) {
    companion object {
        private const val WIDTH: Int = 620;
        private const val GAP: Int = 14;
        private const val FIELD_HEIGHT: Int = 48;
        private const val HEADING_HEIGHT: Int = 26;
        private const val ROW_HEIGHT: Int = 44;
        private const val ROW_GAP: Int = 6;
        private const val ICON_SIZE: Int = 20;
        private const val CLOSE_SIZE: Int = 28;
        private const val QUERY_LENGTH: Int = 48;
        private const val LEVEL_TEXT: String = "Max Level Pets";
        private const val STARS_TEXT: String = "Stars";
        private const val RECENT_TEXT: String = "Recent Searches";
        private const val FOUND_TEXT: String = "Suggestions";
        private const val START_TEXT: String = "Type what you are looking for.";
        private const val LOADING_TEXT: String = "Loading items...";
        private const val NOTHING_TEXT: String = "No item is called that. Press Enter to search anyway.";
    }

    private val Motion: ScreenMotion = ScreenMotion();
    private val CloseHover: Transition = Transition();
    private val HasOptions: Boolean = Place == AuctionBazaarModule.AuctionHouse;
    private val SearchField: InputWidget = InputWidget(Earlier, QUERY_LENGTH, {
        Letter: Char -> !Letter.isISOControl();
    }, {
        _: String -> ShowRows();
    });
    private val LevelSwitch: SwitchWidget = SwitchWidget(AuctionBazaarModule.MaxLevel.Value) {
        Value: Boolean ->
        AuctionBazaarModule.MaxLevel.Value = Value;
        ShowRows();
    };
    private val StarStepper: StepperWidget = StepperWidget(0, AuctionBazaarModule.MOST_STARS, AuctionBazaarModule.Stars.Value) {
        Value: Int ->
        AuctionBazaarModule.Stars.Value = Value;
        ShowRows();
    };
    private val Options: List<BaseWidget> = if (HasOptions) listOf(LevelSwitch, StarStepper) else listOf();
    private var Canvas: Box = Box(0, 0, 0, 0);
    private var Search: Box = Box(0, 0, 0, 0);
    private var Close: Box = Box(0, 0, 0, 0);
    private var Main: Box = Box(0, 0, 0, 0);
    private var Footer: Box = Box(0, 0, 0, 0);
    private var Stock: Market? = null;
    private var Goods: List<Good> = listOf();
    private var Rows: List<SearchRow> = listOf();
    private var Selected: Int = -1;
    private var Query: String? = null;

    override fun init() {
        val Gap: Int = ToGuiPixels(GAP);
        val FieldHeight: Int = ToGuiPixels(FIELD_HEIGHT);
        val RowsHeight: Int = (ToGuiPixels(ROW_HEIGHT) + ToGuiPixels(ROW_GAP)) * MarketPlace.REMEMBERED - ToGuiPixels(ROW_GAP);
        val MainHeight: Int = ToGuiPixels(HEADING_HEIGHT) + RowsHeight + Gap * 2;
        val CanvasWidth: Int = minOf(ToGuiPixels(WIDTH), width);
        val CanvasHeight: Int = FieldHeight + MainHeight + Gap * 3 + if (HasOptions) FieldHeight + Gap else 0;
        Canvas = Box((width - CanvasWidth) / 2, (height - CanvasHeight) / 2, CanvasWidth, CanvasHeight);
        Close = Box(Canvas.Right - Gap - FieldHeight, Canvas.Top + Gap, FieldHeight, FieldHeight);
        Search = Box(Canvas.Left + Gap, Close.Top, Close.Left - Canvas.Left - Gap * 2, FieldHeight);
        Main = Box(Search.Left, Search.Bottom + Gap, Canvas.Width - Gap * 2, MainHeight);
        Footer = Box(Main.Left, Main.Bottom + Gap, Main.Width, FieldHeight);
        val FieldLeft: Int = Real(Search.Left + Gap + ToGuiPixels(ICON_SIZE));
        SearchField.Framed = false;
        SearchField.Placeholder = title.string;
        SearchField.SetBounds(FieldLeft, Real(Search.Top), Real(Search.Right - Gap) - FieldLeft, Real(Search.Height));
        SearchField.Focused = true;
        SearchField.SelectAll();
        PlaceOptions();
        ShowRows();
    }

    override fun setInitialFocus() {
    }

    override fun DrawBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Fresh: Market? = Market.Latest();
        if (Fresh !== Stock) Restock(Fresh);
        Motion.Update();
        Graphics.fill(0, 0, width, height, RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Motion.Opacity));
        Motion.Begin(Graphics, width, height);
        Canvas.Draw(Graphics, Motion.Opacity);
        DrawSearch(Graphics, MouseX, MouseY);
        DrawClose(Graphics, MouseX, MouseY);
        Main.DrawSection(Graphics, Motion.Opacity);
        DrawRows(Graphics, MouseX, MouseY);
        if (HasOptions) DrawOptions(Graphics, MouseX, MouseY);
        Motion.End(Graphics);
    }

    override fun tick() {
        if (Motion.Closed()) minecraft.gui.setScreen(null);
    }

    override fun mouseClicked(Event: MouseButtonEvent, DoubleClick: Boolean): Boolean {
        if (Event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(Event, DoubleClick);
        val RealX: Int = RenderUtil.ToRealPixels(Event.x());
        val RealY: Int = RenderUtil.ToRealPixels(Event.y());
        Options.forEach {
            Option: BaseWidget -> Option.MouseClicked(RealX, RealY);
        };
        SearchField.Focused = !StarStepper.IsTyping();
        if (Search.Contains(Event.x(), Event.y())) SearchField.MouseClicked(RealX, RealY);
        if (Close.Contains(Event.x(), Event.y())) onClose();
        RowAt(Event.x(), Event.y())?.let {
            Row: SearchRow -> if (Row.OverRemove(Event.x(), Event.y())) Forget(Row) else Submit(Row.Name);
        };
        return true;
    }

    override fun mouseDragged(Event: MouseButtonEvent, DeltaX: Double, DeltaY: Double): Boolean {
        val RealX: Int = RenderUtil.ToRealPixels(Event.x());
        val RealY: Int = RenderUtil.ToRealPixels(Event.y());
        if (StarStepper.IsTyping()) StarStepper.MouseDragged(RealX, RealY) else SearchField.MouseDragged(RealX, RealY);
        return true;
    }

    override fun charTyped(Event: CharacterEvent): Boolean {
        if (StarStepper.IsTyping()) StarStepper.CharTyped(Event.codepointAsString()) else SearchField.CharTyped(Event.codepointAsString());
        return true;
    }

    override fun keyPressed(Event: KeyEvent): Boolean {
        if (StarStepper.IsTyping()) {
            StarStepper.KeyPressed(Event.key(), Event.modifiers());
            SearchField.Focused = !StarStepper.IsTyping();
            return true;
        }
        when (Event.key()) {
            InputConstants.KEY_ESCAPE -> onClose();
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> Submit(Rows.getOrNull(Selected)?.Name ?: SearchField.Text().trim());
            InputConstants.KEY_DOWN -> Selected = minOf(Selected + 1, Rows.lastIndex);
            InputConstants.KEY_UP -> Selected = maxOf(Selected - 1, -1);
            InputConstants.KEY_TAB -> Rows.getOrNull(maxOf(Selected, 0))?.let(::Complete);
            else -> SearchField.KeyPressed(Event.key(), Event.modifiers());
        }
        return true;
    }

    override fun onClose() {
        Motion.Close();
    }

    override fun removed() {
        StarStepper.Blur();
        SearchField.Focused = false;
        Answer(Query);
    }

    override fun isPauseScreen(): Boolean {
        return false;
    }

    private fun Submit(Text: String) {
        if (Text.isNotEmpty()) Place.Remember(Text);
        Query = Known(Text)?.Query(AuctionBazaarModule.MaxLevel.Value, AuctionBazaarModule.Stars.Value) ?: Text;
        minecraft.gui.setScreen(null);
    }

    private fun Complete(Row: SearchRow) {
        SearchField.SetText(Row.Name);
        ShowRows();
    }

    private fun Forget(Row: SearchRow) {
        Place.Forget(Row.Name);
        ShowRows();
    }

    private fun Restock(Fresh: Market?) {
        Stock = Fresh;
        Goods = Fresh?.let(Place.Goods) ?: listOf();
        ShowRows();
    }

    private fun ShowRows() {
        Selected = -1;
        val Text: String = SearchField.Text();
        Rows = if (Text.isBlank()) Place.Recent().map(::RecentRow) else Good.Matching(Goods, Text, MarketPlace.REMEMBERED).map(::FoundRow);
        PlaceRows();
    }

    private fun RecentRow(Text: String): SearchRow {
        val Match: Good? = Known(Text);
        return SearchRow(Text, Match?.let(::Title) ?: Text, Match?.Icon ?: ItemStack.EMPTY, true);
    }

    private fun FoundRow(Match: Good): SearchRow {
        return SearchRow(Match.Name, Title(Match), Match.Icon, false);
    }

    private fun Title(Match: Good): String {
        return Match.Title(AuctionBazaarModule.MaxLevel.Value, AuctionBazaarModule.Stars.Value);
    }

    private fun Known(Text: String): Good? {
        return Goods.firstOrNull {
            Match: Good -> Match.Name.equals(Text, true);
        };
    }

    private fun PlaceRows() {
        val Gap: Int = ToGuiPixels(GAP);
        val Height: Int = ToGuiPixels(ROW_HEIGHT);
        val Top: Int = Main.Top + Gap + ToGuiPixels(HEADING_HEIGHT);
        Rows.forEachIndexed {
            Index: Int, Row: SearchRow -> Row.Bounds = Box(Main.Left + Gap, Top + (Height + ToGuiPixels(ROW_GAP)) * Index, Main.Width - Gap * 2, Height);
        };
    }

    private fun PlaceOptions() {
        val Middle: Int = Real(Footer.Top) + Real(Footer.Height) / 2;
        val SwitchWidth: Int = RenderUtil.ScalePixels(SwitchWidget.WIDTH);
        val SwitchHeight: Int = RenderUtil.ScalePixels(SwitchWidget.HEIGHT);
        val StepperWidth: Int = RenderUtil.ScalePixels(StepperWidget.WIDTH);
        val StepperHeight: Int = RenderUtil.ScalePixels(StepperWidget.HEIGHT);
        val Half: Int = Real(Footer.Left) + Real(Footer.Width) / 2;
        LevelSwitch.SetBounds(Half - RenderUtil.ScalePixels(GAP) - SwitchWidth, Middle - SwitchHeight / 2, SwitchWidth, SwitchHeight);
        StarStepper.SetBounds(Real(Footer.Right) - RenderUtil.ScalePixels(GAP) - StepperWidth, Middle - StepperHeight / 2, StepperWidth, StepperHeight);
    }

    private fun RowAt(PointX: Double, PointY: Double): SearchRow? {
        return Rows.firstOrNull {
            Row: SearchRow -> Row.Bounds.Contains(PointX, PointY);
        };
    }

    private fun DrawSearch(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Search.DrawSection(Graphics, Motion.Opacity, if (SearchField.Focused) ThemeUtil.MUTED_FOREGROUND else ThemeUtil.BORDER);
        SearchField.Opacity = Motion.Opacity;
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Icon(Graphics, "search", Real(Search.Left) + RenderUtil.ScalePixels(GAP), Real(Search.Top), RenderUtil.ScalePixels(ICON_SIZE), Real(Search.Height), ICON_SIZE, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Motion.Opacity));
        SearchField.Render(Graphics, Real(MouseX), Real(MouseY));
        RenderUtil.EndHighResolution(Graphics);
        if (Search.Contains(MouseX.toDouble(), MouseY.toDouble())) Graphics.requestCursor(CursorTypes.IBEAM);
    }

    private fun DrawClose(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Hovered: Boolean = Close.Contains(MouseX.toDouble(), MouseY.toDouble());
        val Progress: Float = CloseHover.Toward(Hovered);
        Close.DrawSection(Graphics, Motion.Opacity, ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Progress, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Icon(Graphics, "x", Real(Close.Left), Real(Close.Top), Real(Close.Width), Real(Close.Height), CLOSE_SIZE, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Motion.Opacity));
        RenderUtil.EndHighResolution(Graphics);
        if (Hovered) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    private fun DrawRows(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Typed: Boolean = SearchField.Text().isNotBlank();
        Rows.forEachIndexed {
            Index: Int, Row: SearchRow -> Row.Draw(Graphics, MouseX, MouseY, Index == Selected, Motion.Opacity);
        };
        if (RowAt(MouseX.toDouble(), MouseY.toDouble()) != null) Graphics.requestCursor(CursorTypes.POINTING_HAND);
        val Muted: Int = RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Motion.Opacity);
        RenderUtil.BeginHighResolution(Graphics);
        if (Rows.isEmpty()) {
            RenderUtil.CenteredText(Graphics, font, EmptyText(Typed), Real(Main.Left) + Real(Main.Width) / 2.0f, Real(Main.Top) + Real(Main.Height) / 2.0f, Muted);
        } else {
            RenderUtil.Text(Graphics, if (Typed) FOUND_TEXT else RECENT_TEXT, Real(Main.Left) + RenderUtil.ScalePixels(GAP), Real(Main.Top) + RenderUtil.ScalePixels(GAP), Muted, RenderUtil.TextScale());
        }
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun EmptyText(Typed: Boolean): String {
        if (!Typed) return START_TEXT;
        return if (Stock == null) Market.Problem ?: LOADING_TEXT else NOTHING_TEXT;
    }

    private fun DrawOptions(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Scale: Float = RenderUtil.TextScale();
        val Color: Int = RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Motion.Opacity);
        val TextY: Int = Real(Footer.Top) + (Real(Footer.Height) - RenderUtil.TextHeight(Scale)) / 2;
        val Inset: Int = RenderUtil.ScalePixels(GAP);
        Footer.DrawSection(Graphics, Motion.Opacity);
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Text(Graphics, LEVEL_TEXT, Real(Footer.Left) + Inset, TextY, Color, Scale);
        RenderUtil.Text(Graphics, STARS_TEXT, Real(Footer.Left) + Real(Footer.Width) / 2 + Inset, TextY, Color, Scale);
        for (Option: BaseWidget in Options) {
            Option.Opacity = Motion.Opacity;
            Option.Render(Graphics, Real(MouseX), Real(MouseY));
            Option.Cursor(Real(MouseX), Real(MouseY))?.let(Graphics::requestCursor);
        }
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Real(Value: Int): Int {
        return RenderUtil.ToRealPixels(Value.toDouble());
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / minecraft.window.guiScale;
    }
}