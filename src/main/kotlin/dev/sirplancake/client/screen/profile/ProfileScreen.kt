package dev.sirplancake.client.screen.profile;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.profile.HypixelAPI;
import dev.sirplancake.client.profile.PlayerProfiles;
import dev.sirplancake.client.profile.SkyBlockProfile;
import dev.sirplancake.client.screen.Box;
import dev.sirplancake.client.screen.MenuTooltip;
import dev.sirplancake.client.screen.ScreenMotion;
import dev.sirplancake.client.screen.Scrollbar;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.PlasmaUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.JiggleScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import kotlin.math.ceil;
import kotlin.math.roundToInt;

class ProfileScreen(Name: String) : JiggleScreen(Component.literal("Profile Viewer")) {
    companion object {
        private const val CANVAS_WIDTH: Int = 990;
        private const val CANVAS_HEIGHT: Int = 576;
        private const val DROPDOWN_WIDTH: Int = 236;
        private const val TAB_GAP: Int = 8;
        private const val AWAY: Int = -1;
        private const val ROW_HEIGHT: Int = 42;
        private const val GAP: Int = 14;
        private const val GUTTER: Int = 6;
        private const val ICON_SIZE: Int = 20;
        private const val CLOSE_SIZE: Int = 28;
        private const val SCROLL_STEP: Int = 60;
        private const val NAME_LENGTH: Int = 16;
        private const val LOADING_TEXT: String = "Profiles";
        private const val SEARCH_TEXT: String = "Look up a player";
    }

    private val Stored: StoragePage = StoragePage();
    private val Tabs: List<ItemTab> = listOf(
        ItemTab("Overview", {
            Figure.Head;
        }, OverviewPage::Draw),
        Tab("Networth", "Networth", NetworthPage::Draw),
        Tab("Dungeons", "catacombs", DungeonsPage::Draw),
        Tab("Storage", "Ender Chest", Stored::Draw),
        Tab("Slayers", "Slayers", ComingSoonPage::Draw),
        Tab("Pets", "Pets", ComingSoonPage::Draw)
    );
    private val Tooltip: MenuTooltip = MenuTooltip();
    private val Motion: ScreenMotion = ScreenMotion();
    private val SearchHighlight: Transition = Transition();
    private val CloseHover: Transition = Transition();
    private val SearchField: InputWidget = InputWidget("", NAME_LENGTH, {
        Letter: Char -> Letter.isLetterOrDigit() || Letter == '_';
    }, {
    });
    private var Scroller: Scrollbar = Scrollbar();
    private var Canvas: Box = Box(0, 0, 0, 0);
    private var TopBar: Box = Box(0, 0, 0, 0);
    private var Picker: Box = Box(0, 0, 0, 0);
    private var Dropdown: SelectWidget = SelectWidget(listOf(), setOf(LOADING_TEXT));
    private var Search: Box = Box(0, 0, 0, 0);
    private var Close: Box = Box(0, 0, 0, 0);
    private var Main: Box = Box(0, 0, 0, 0);
    private var Figure: PlayerFigure = PlayerFigure(Name);
    private var Status: String = "";
    private var Found: PlayerProfiles? = null;
    private var Chosen: Int = 0;
    private var Selected: Int = 0;
    private var ContentHeight: Int = 0;
    private var Overflowed: Boolean = false;
    private var Lookup: Int = 0;
    private var PageHint: List<String>? = null;
    private var Picked: (() -> WorthModal?)? = null;
    private var Modal: WorthModal? = null;

    init {
        LookUp(Name);
    }

    override fun init() {
        val Gap: Int = ToGuiPixels(GAP);
        val RowHeight: Int = ToGuiPixels(ROW_HEIGHT);
        val CanvasWidth: Int = minOf(ToGuiPixels(CANVAS_WIDTH), width);
        val CanvasHeight: Int = minOf(ToGuiPixels(CANVAS_HEIGHT), height);
        Canvas = Box((width - CanvasWidth) / 2, (height - CanvasHeight) / 2, CanvasWidth, CanvasHeight);
        TopBar = Box(Canvas.Left + Gap, Canvas.Top + Gap, Canvas.Width - Gap * 2, RowHeight + Gap * 2);
        val Space: Int = ToGuiPixels(TAB_GAP);
        Tabs.forEachIndexed {
            Index: Int, Entry: ItemTab -> Entry.Bounds = Box(TopBar.Left + Gap + (RowHeight + Space) * Index, TopBar.Top + Gap, RowHeight, RowHeight);
        };
        val SearchLeft: Int = Tabs.last().Bounds.Right + Gap;
        Close = Box(TopBar.Right - Gap - RowHeight, TopBar.Top + Gap, RowHeight, RowHeight);
        Picker = Box(Close.Left - Gap - ToGuiPixels(DROPDOWN_WIDTH), TopBar.Top + Gap, ToGuiPixels(DROPDOWN_WIDTH), RowHeight);
        Search = Box(SearchLeft, Close.Top, Picker.Left - SearchLeft - Gap, RowHeight);
        Main = Box(TopBar.Left, TopBar.Bottom + Gap, TopBar.Width, Canvas.Bottom - TopBar.Bottom - Gap * 2);
        ContentHeight = 0;
        Overflowed = false;
        PlaceDropdown();
        val FieldLeft: Int = Real(Search.Left + Gap + ToGuiPixels(ICON_SIZE));
        SearchField.Framed = false;
        SearchField.Placeholder = SEARCH_TEXT;
        SearchField.SetBounds(FieldLeft, Real(Search.Top), Real(Search.Right - Gap) - FieldLeft, Real(Search.Height));
    }

    private fun Tab(Name: String, Icon: String, Page: (ProfilePainter, SkyBlockProfile) -> Int): ItemTab {
        return ItemTab(Name, {
            ProfileIcons.Of(Icon);
        }, Page);
    }

    private fun PlaceDropdown() {
        Dropdown.SetBounds(Real(Picker.Left), Real(Picker.Top), Real(Picker.Width), Real(Picker.Height));
    }

    override fun setInitialFocus() {
    }

    override fun DrawBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Motion.Update();
        if (minecraft.level == null) PlasmaUtil.Draw(Graphics, width, height) else Graphics.fill(0, 0, width, height, RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Motion.Opacity));
        Motion.Begin(Graphics, width, height);
        Canvas.Draw(Graphics, Motion.Opacity);
        TopBar.DrawSection(Graphics, Motion.Opacity);
        Main.DrawSection(Graphics, Motion.Opacity);
        val Open: WorthModal? = Modal;
        val Covered: Boolean = Open != null || Dropdown.HasOverlay();
        val PointX: Int = if (Covered) AWAY else MouseX;
        val PointY: Int = if (Covered) AWAY else MouseY;
        Tabs.forEachIndexed {
            Index: Int, Entry: ItemTab -> Entry.Draw(Graphics, PointX.toDouble(), PointY.toDouble(), Index == Selected, Motion.Opacity);
        };
        DrawSearch(Graphics, PointX.toDouble(), PointY.toDouble());
        DrawClose(Graphics, PointX.toDouble(), PointY.toDouble());
        val Shown: SkyBlockProfile? = Current();
        PageHint = null;
        Picked = null;
        if (Shown != null) DrawPage(Graphics, Shown, PointX, PointY) else DrawStatus(Graphics);
        DrawDropdown(Graphics, RenderUtil.ToRealPixels((if (Open != null) AWAY else MouseX).toDouble()), RenderUtil.ToRealPixels((if (Open != null) AWAY else MouseY).toDouble()));
        Motion.End(Graphics);
        Open?.Draw(Graphics, width, height, MouseX, MouseY);
        val Hint: List<String>? = Tabs.firstOrNull {
            Entry: ItemTab -> Entry.Bounds.Contains(PointX.toDouble(), PointY.toDouble());
        }?.let {
            Entry: ItemTab -> listOf(Entry.Name);
        } ?: PageHint;
        Tooltip.Draw(Graphics, Hint, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
    }

    override fun tick() {
        if (Modal?.Closed() == true) Modal = null;
        if (Motion.Closed()) minecraft.gui.setScreen(null);
    }

    override fun mouseClicked(Event: MouseButtonEvent, DoubleClick: Boolean): Boolean {
        if (Event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(Event, DoubleClick);
        val Open: WorthModal? = Modal;
        if (Open != null) {
            Open.Press(Event.x(), Event.y());
            return true;
        }
        if (Found != null && Dropdown.MouseClicked(RenderUtil.ToRealPixels(Event.x()), RenderUtil.ToRealPixels(Event.y()))) return true;
        SearchField.Focused = Search.Contains(Event.x(), Event.y());
        if (SearchField.Focused) SearchField.MouseClicked(RenderUtil.ToRealPixels(Event.x()), RenderUtil.ToRealPixels(Event.y()));
        if (Close.Contains(Event.x(), Event.y())) onClose();
        val Pressed: Int = Tabs.indexOfFirst {
            Entry: ItemTab -> Entry.Bounds.Contains(Event.x(), Event.y());
        };
        if (Pressed >= 0) ShowPage(Pressed);
        if (Current() == null || Scroller.Press(Event.x(), Event.y())) return true;
        if (Selected == 0) Figure.Press(Event.x(), Event.y());
        if (Main.Contains(Event.x(), Event.y())) Modal = Picked?.invoke();
        return true;
    }

    override fun mouseDragged(Event: MouseButtonEvent, DeltaX: Double, DeltaY: Double): Boolean {
        Modal?.Drag(Event.y());
        Scroller.Drag(Event.y());
        Figure.Drag(Event, DeltaX, DeltaY);
        SearchField.MouseDragged(RenderUtil.ToRealPixels(Event.x()), RenderUtil.ToRealPixels(Event.y()));
        return true;
    }

    override fun mouseReleased(Event: MouseButtonEvent): Boolean {
        Modal?.Release();
        Scroller.Release();
        Figure.Release();
        return super.mouseReleased(Event);
    }

    override fun mouseScrolled(MouseX: Double, MouseY: Double, Horizontal: Double, Vertical: Double): Boolean {
        val Open: WorthModal? = Modal;
        if (Open != null) {
            Open.Scroll(Vertical);
            return true;
        }
        Scroller.Scroll(-(Vertical * ToGuiPixels(SCROLL_STEP)).roundToInt());
        return true;
    }

    override fun charTyped(Event: CharacterEvent): Boolean {
        if (!SearchField.Focused) return super.charTyped(Event);
        SearchField.CharTyped(Event.codepointAsString());
        return true;
    }

    override fun keyPressed(Event: KeyEvent): Boolean {
        if (!SearchField.Focused) return super.keyPressed(Event);
        val Submitted: Boolean = Event.key() == InputConstants.KEY_RETURN || Event.key() == InputConstants.KEY_NUMPADENTER;
        SearchField.KeyPressed(Event.key(), Event.modifiers());
        if (Submitted && SearchField.Text().isNotEmpty()) {
            LookUp(SearchField.Text());
            SearchField.SetText("");
        }
        return true;
    }

    override fun onClose() {
        val Open: WorthModal? = Modal;
        if (Open != null) {
            Open.Dismiss();
            return;
        }
        Motion.Close();
    }

    override fun isPauseScreen(): Boolean {
        return false;
    }

    private fun LookUp(Name: String) {
        val Request: Int = ++Lookup;
        Figure = PlayerFigure(Name);
        Found = null;
        Dropdown = SelectWidget(listOf(), setOf(LOADING_TEXT));
        PlaceDropdown();
        Status = "Loading " + Name + "...";
        HypixelAPI.Load(Name, {
            Result: PlayerProfiles -> if (Request == Lookup) Show(Result);
        }, {
            Reason: String -> if (Request == Lookup) Status = Reason;
        });
    }

    private fun Show(Result: PlayerProfiles) {
        Figure = PlayerFigure(Result.PlayerName, Result.RankColor);
        Found = Result;
        val Titles: List<String> = Result.Profiles.map(SkyBlockProfile::Title);
        Dropdown = SelectWidget(Titles, setOf(Titles.first())) {
            Picked: Set<String> -> ShowProfile(Titles.indexOf(Picked.first()));
        };
        PlaceDropdown();
        ShowProfile(0);
    }

    private fun ShowProfile(Index: Int) {
        Chosen = Index;
        ResetScroll();
        Current()?.let(HypixelAPI::LoadWorth);
    }

    private fun ShowPage(Index: Int) {
        Selected = Index;
        ResetScroll();
    }

    private fun ResetScroll() {
        Scroller = Scrollbar();
        ContentHeight = 0;
        Overflowed = false;
    }

    private fun Current(): SkyBlockProfile? {
        return Found?.Profiles?.getOrNull(Chosen);
    }

    private fun DrawDropdown(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Dropdown.Opacity = Motion.Opacity;
        RenderUtil.BeginHighResolution(Graphics);
        Dropdown.Render(Graphics, MouseX, MouseY);
        Dropdown.RenderOverlay(Graphics, MouseX, MouseY);
        RenderUtil.EndHighResolution(Graphics);
        if (Found != null) Dropdown.Cursor(MouseX, MouseY)?.let(Graphics::requestCursor);
    }

    private fun DrawSearch(Graphics: GuiGraphicsExtractor, PointX: Double, PointY: Double) {
        Search.DrawSection(Graphics, Motion.Opacity, ARGB.srgbLerp(SearchHighlight.Toward(SearchField.Focused), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND));
        SearchField.Opacity = Motion.Opacity;
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Icon(Graphics, "search", Real(Search.Left) + RenderUtil.ScalePixels(GAP), Real(Search.Top), RenderUtil.ScalePixels(ICON_SIZE), Real(Search.Height), ICON_SIZE, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Motion.Opacity));
        SearchField.Render(Graphics, RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
        RenderUtil.EndHighResolution(Graphics);
        if (Search.Contains(PointX, PointY)) Graphics.requestCursor(CursorTypes.IBEAM);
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

    private fun DrawPage(Graphics: GuiGraphicsExtractor, Shown: SkyBlockProfile, MouseX: Int, MouseY: Int) {
        val Area: Box = Box(Main.Left, Main.Top + 1, Main.Width, Main.Height - 2);
        if (Area.Width <= 0 || Area.Height <= 0) return;
        val Padding: Int = RenderUtil.ScalePixels(GAP);
        val UnitSize: Float = RenderUtil.TextScale() / 2.0f;
        Scroller.Update(Area, ContentHeight);
        if (ContentHeight > Area.Height) Overflowed = true;
        val Gutter: Int = if (Overflowed) RenderUtil.ScalePixels(GUTTER) else 0;
        val Width: Int = ((Real(Area.Width) - Padding * 2 - Gutter) / UnitSize).toInt();
        val Height: Int = ((Real(Main.Height) - Padding * 2) / UnitSize).toInt();
        Graphics.enableScissor(Area.Left, Area.Top, Area.Right, Area.Bottom);
        RenderUtil.BeginHighResolution(Graphics);
        val Painter: ProfilePainter = ProfilePainter(Graphics, Real(Area.Left) + Padding, Real(Main.Top - Scroller.Offset()) + Padding, Width, Height, Motion.Opacity, Figure, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        val Used: Int = Tabs[Selected].Page(Painter, Shown) - ProfilePainter.GAP;
        if (Area.Contains(MouseX.toDouble(), MouseY.toDouble())) {
            PageHint = Painter.Hint;
            Picked = Painter.Picked;
        }
        if (Picked != null) Graphics.requestCursor(CursorTypes.POINTING_HAND);
        RenderUtil.EndHighResolution(Graphics);
        Graphics.disableScissor();
        ContentHeight = ceil((Used * UnitSize + Padding * 2) / minecraft.window.guiScale).toInt() - (Main.Height - Area.Height);
        Scroller.Draw(Graphics, MouseX, MouseY, Motion.Opacity);
        if (Scroller.Over(MouseX.toDouble(), MouseY.toDouble())) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    private fun DrawStatus(Graphics: GuiGraphicsExtractor) {
        val CenterX: Float = RenderUtil.ToRealPixels(Main.Left + Main.Width / 2.0).toFloat();
        val CenterY: Float = RenderUtil.ToRealPixels(Main.Top + Main.Height / 2.0).toFloat();
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.CenteredText(Graphics, font, Status, CenterX, CenterY, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Motion.Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Real(Value: Int): Int {
        return RenderUtil.ToRealPixels(Value.toDouble());
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / minecraft.window.guiScale;
    }
}
