package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.ModuleManager;
import dev.sirplancake.client.screen.widget.ModuleWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.update.VersionChecker;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.PlasmaUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.JiggleScreen;
import dev.sirplancake.client.version.Textures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

class ConfigScreen(private val Parent: Screen?, private val ShowDemo: Boolean = false) : JiggleScreen(Component.literal(JiggleClient.NAME)) {
    companion object {
        private const val CANVAS_WIDTH: Int = 990;
        private const val CANVAS_HEIGHT: Int = 576;
        private const val SIDEBAR_WIDTH: Int = 234;
        private const val SEARCH_HEIGHT: Int = 48;
        private const val GAP: Int = 14;
        private const val ICON_SIZE: Int = 20;
        private const val CLOSE_SIZE: Int = 28;
        private const val SEARCH_LENGTH: Int = 32;
        private const val TITLE_GROWTH: Float = 1.4f;
        private const val TITLE_CENTER: Float = 0.32f;
        private const val VERSION_CENTER: Float = 0.88f;
        private const val VERSION_SHRINK: Float = 0.8f;
        private const val MODULE_COLUMNS: Int = 2;
        private const val PAGE_SHARE: Float = 0.95f;
        private val TABS: Map<Int, List<String>> = mapOf(Module.DUNGEONS to listOf("Solvers", "Messages", "Rendering", "Other"), Module.MINING to listOf("Rendering"), Module.MISCELLANEOUS to listOf("Rendering", "Automation", "Other"));
        private const val HOVER_RATE: Float = 16.0f;
        private const val SEARCH_TEXT: String = "Search";
        private const val EMPTY_TEXT: String = "There are no settings here yet.";
        private const val NO_RESULTS_TEXT: String = "No settings match your search.";
        private const val OPEN_SECONDS: Float = 0.28f;
        private const val CLOSE_SECONDS: Float = 0.1f;
        private const val OPEN_SCALE: Float = 0.9f;
        private const val CLOSE_SCALE: Float = 0.96f;
        private val SEARCH_ICON: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/search.png");
        private val CLOSE_ICON: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/x.png");
        private var Selected: Int = 0;
    }

    private val Items: List<SidebarItem> = if (ShowDemo) listOf(SidebarItem("Demo UI", "puzzle")) else listOf(SidebarItem("Dungeons", "castle"), SidebarItem("Mining", "pickaxe"), SidebarItem("Miscellaneous", "grid"));
    private val EditButton: SidebarItem = SidebarItem("Edit GUI", "move", true);
    private val Demo: TabPanel = TabPanel(DemoRows.Create {
        Next: SettingsPage -> ShowPage(Next);
    });
    private var Panels: Map<Int, TabPanel> = mapOf();
    private val SearchHighlight: Transition = Transition();
    private var Shown: List<ModuleRow> = listOf();
    private var Page: SettingsPage? = null;
    private var Canvas: Box = Box(0, 0, 0, 0);
    private var Sidebar: Box = Box(0, 0, 0, 0);
    private var Content: Box = Box(0, 0, 0, 0);
    private var Search: Box = Box(0, 0, 0, 0);
    private var Close: Box = Box(0, 0, 0, 0);
    private var Main: Box = Box(0, 0, 0, 0);
    private var Query: String = "";
    private var SearchDragging: Boolean = false;
    private val SearchField: InputWidget = InputWidget(Query, SEARCH_LENGTH, {
        Character: Char -> !Character.isISOControl();
    }, {
        Text: String ->
        Query = Text;
        ShowRows();
    });
    private var OpenedAt: Long = System.nanoTime();
    private var ClosedAt: Long? = null;
    private var CloseFrom: Float = 1.0f;
    private var Opacity: Float = 0.0f;
    private var Zoom: Float = OPEN_SCALE;
    private var CloseHover: Float = 0.0f;
    private var LastFrame: Long = System.nanoTime();

    override fun init() {
        val Gap: Int = ToGuiPixels(GAP);
        val SearchHeight: Int = ToGuiPixels(SEARCH_HEIGHT);
        val CanvasWidth: Int = minOf(ToGuiPixels(CANVAS_WIDTH), width);
        val CanvasHeight: Int = minOf(ToGuiPixels(CANVAS_HEIGHT), height);
        Canvas = Box((width - CanvasWidth) / 2, (height - CanvasHeight) / 2, CanvasWidth, CanvasHeight);
        Sidebar = Box(Canvas.Left + Gap, Canvas.Top + Gap, ToGuiPixels(SIDEBAR_WIDTH), Canvas.Height - Gap * 2);
        Content = Box(Sidebar.Right + Gap, Sidebar.Top, Canvas.Right - Sidebar.Right - Gap * 2, Sidebar.Height);
        Close = Box(Content.Right - Gap - SearchHeight, Content.Top + Gap, SearchHeight, SearchHeight);
        Search = Box(Content.Left + Gap, Close.Top, Close.Left - Content.Left - Gap * 2, SearchHeight);
        Main = Box(Search.Left, Search.Bottom + Gap, Content.Width - Gap * 2, Content.Bottom - Search.Bottom - Gap * 2);
        Items.forEachIndexed {
            Index: Int, Item: SidebarItem -> Item.Bounds = Box(Sidebar.Left + Gap, Main.Top + (SearchHeight + Gap / 2) * Index, Sidebar.Width - Gap * 2, SearchHeight);
        };

        EditButton.Bounds = Box(Sidebar.Left + Gap, Sidebar.Bottom - Gap - SearchHeight, Sidebar.Width - Gap * 2, SearchHeight);

        val FieldLeft: Int = RenderUtil.ToRealPixels((Search.Left + Gap + ToGuiPixels(ICON_SIZE)).toDouble());
        SearchField.Framed = false;
        SearchField.Placeholder = SEARCH_TEXT;
        SearchField.SetBounds(FieldLeft, RenderUtil.ToRealPixels(Search.Top.toDouble()), RenderUtil.ToRealPixels((Search.Right - Gap).toDouble()) - FieldLeft, RenderUtil.ToRealPixels(Search.Height.toDouble()));
        ShowRows();
    }

    override fun setInitialFocus() {
    }

    override fun DrawBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Animate();
        if (minecraft.level == null) PlasmaUtil.Draw(Graphics, width, height) else Graphics.fill(0, 0, width, height, RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Opacity));
        BeginZoom(Graphics);
        val Open: SettingsPage? = Page;
        val PageWidth: Int = (Canvas.Width * PAGE_SHARE).toInt();
        if (Open != null) Open.Draw(Graphics, Box(Canvas.Left + (Canvas.Width - PageWidth) / 2, Canvas.Top, PageWidth, Canvas.Height), MouseX, MouseY, Opacity) else DrawMenu(Graphics, MouseX, MouseY);
        Graphics.pose().popMatrix();
    }

    private fun DrawMenu(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val OverClose: Boolean = Close.Contains(MouseX.toDouble(), MouseY.toDouble());
        UpdateHover(OverClose);
        Canvas.Draw(Graphics, Opacity);
        Sidebar.DrawSection(Graphics, Opacity);
        DrawTitle(Graphics);
        val Hovered: SidebarItem? = ItemAt(MouseX.toDouble(), MouseY.toDouble());
        Items.forEachIndexed {
            Index: Int, Item: SidebarItem -> Item.Draw(Graphics, Item == Hovered, Index == Current() && Query.isBlank(), Opacity);
        };
        val OverEdit: Boolean = EditButton.Bounds.Contains(MouseX.toDouble(), MouseY.toDouble());
        EditButton.Draw(Graphics, OverEdit, false, Opacity);
        Content.DrawSection(Graphics, Opacity);
        Search.DrawSection(Graphics, Opacity, ARGB.srgbLerp(SearchHighlight.Toward(SearchField.Focused), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND));
        Close.DrawSection(Graphics, Opacity, ARGB.srgbLerp(CloseHover, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(CloseHover, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        Main.DrawSection(Graphics, Opacity);
        val RowCursor: CursorType? = RowAt(MouseX.toDouble(), MouseY.toDouble())?.Cursor(MouseX.toDouble(), MouseY.toDouble());
        Shown.forEach {
            Row: ModuleRow -> Row.Draw(Graphics, MouseX, MouseY, Opacity);
        };
        val Shelf: TabPanel? = Panel();
        if (Shelf != null) Shelf.Draw(Graphics, Main, MouseX, MouseY, Opacity) else if (Shown.isEmpty()) DrawEmptyText(Graphics);
        DrawIcon(Graphics, SEARCH_ICON, ICON_SIZE, Search.Left + ToGuiPixels(GAP) + ToGuiPixels(ICON_SIZE) / 2.0, Search, ThemeUtil.MUTED_FOREGROUND);
        DrawIcon(Graphics, CLOSE_ICON, CLOSE_SIZE, Close.Left + Close.Width / 2.0, Close, ThemeUtil.FOREGROUND);
        DrawSearchText(Graphics, MouseX, MouseY);
        if (OverClose || OverEdit || RowCursor != null || Hovered != null) Graphics.requestCursor(CursorTypes.POINTING_HAND);
        if (Search.Contains(MouseX.toDouble(), MouseY.toDouble())) Graphics.requestCursor(CursorTypes.IBEAM);
    }

    override fun DrawForeground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Open: SettingsPage? = Page;
        val Shelf: TabPanel? = Panel();
        if (Open == null && Shelf == null) return;
        Graphics.nextStratum();
        BeginZoom(Graphics);
        if (Open != null) Open.DrawOverlay(Graphics, MouseX, MouseY) else Shelf?.DrawOverlay(Graphics, MouseX, MouseY);
        Graphics.pose().popMatrix();
    }

    private fun DrawSearchText(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        SearchField.Opacity = Opacity;
        RenderUtil.BeginHighResolution(Graphics);
        SearchField.Render(Graphics, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        RenderUtil.EndHighResolution(Graphics);
    }

    override fun tick() {
        val Since: Long = ClosedAt ?: return;
        if (AnimationUtil.SecondsSince(Since) >= CLOSE_SECONDS) minecraft.gui.setScreen(Parent);
    }

    override fun mouseClicked(Event: MouseButtonEvent, DoubleClick: Boolean): Boolean {
        val Open: SettingsPage? = Page;
        if (Open != null) {
            if (Event.button() != InputConstants.MOUSE_BUTTON_LEFT) return true;
            if (Open.OverClose(Event.x(), Event.y())) ShowPage(null) else Open.Press(Event.x(), Event.y());
            return true;
        }
        val Shelf: TabPanel? = Panel();
        if (Event.button() == InputConstants.MOUSE_BUTTON_LEFT && Shelf != null && (Shelf.HasOverlay() || Main.Contains(Event.x(), Event.y()))) {
            SearchField.Focused = false;
            Shelf.Press(Event.x(), Event.y());
            return true;
        }
        Shelf?.Blur();
        if (Event.button() == InputConstants.MOUSE_BUTTON_LEFT && Close.Contains(Event.x(), Event.y())) {
            onClose();
            return true;
        }
        if (Event.button() == InputConstants.MOUSE_BUTTON_LEFT && EditButton.Bounds.Contains(Event.x(), Event.y())) {
            minecraft.gui.setScreen(GUIEditScreen());
            return true;
        }
        val PressedRow: ModuleRow? = RowAt(Event.x(), Event.y());
        if (Event.button() == InputConstants.MOUSE_BUTTON_LEFT && PressedRow != null) {
            PressRow(PressedRow, Event.x(), Event.y());
            return true;
        }
        val Pressed: SidebarItem? = ItemAt(Event.x(), Event.y());
        if (Event.button() == InputConstants.MOUSE_BUTTON_LEFT && Pressed != null) {
            if (!ShowDemo) Selected = Items.indexOf(Pressed);
            SearchField.SetText("");
            SearchField.Focused = false;
            Query = "";
            ShowRows();
            return true;
        }
        SearchField.Focused = Event.button() == InputConstants.MOUSE_BUTTON_LEFT && Search.Contains(Event.x(), Event.y());
        if (!SearchField.Focused) return super.mouseClicked(Event, DoubleClick);
        SearchField.MouseClicked(RenderUtil.ToRealPixels(Event.x()), RenderUtil.ToRealPixels(Event.y()));
        SearchDragging = true;
        return true;
    }

    override fun mouseDragged(Event: MouseButtonEvent, DeltaX: Double, DeltaY: Double): Boolean {
        if (Page == null && SearchDragging) {
            SearchField.MouseDragged(RenderUtil.ToRealPixels(Event.x()), RenderUtil.ToRealPixels(Event.y()));
            return true;
        }
        val Open: SettingsPage? = Page;
        if (Open != null) {
            Open.Drag(Event.x(), Event.y());
            return true;
        }
        val Shelf: TabPanel = Panel() ?: return super.mouseDragged(Event, DeltaX, DeltaY);
        Shelf.Drag(Event.x(), Event.y());
        return true;
    }

    override fun mouseReleased(Event: MouseButtonEvent): Boolean {
        Panel()?.Release();
        Page?.Release();
        SearchDragging = false;
        return super.mouseReleased(Event);
    }

    override fun mouseScrolled(MouseX: Double, MouseY: Double, Horizontal: Double, Vertical: Double): Boolean {
        val Open: SettingsPage? = Page;
        if (Open != null) {
            Open.Scroll(Vertical);
            return true;
        }
        val Shelf: TabPanel = Panel() ?: return super.mouseScrolled(MouseX, MouseY, Horizontal, Vertical);
        Shelf.Scroll(Vertical);
        return true;
    }

    override fun charTyped(Event: CharacterEvent): Boolean {
        if (Page?.Type(Event.codepointAsString()) == true) return true;
        if (Page == null && SearchField.Focused) {
            SearchField.CharTyped(Event.codepointAsString());
            return true;
        }
        if (Page == null && Panel()?.Type(Event.codepointAsString()) == true) return true;
        return super.charTyped(Event);
    }

    override fun keyPressed(Event: KeyEvent): Boolean {
        val Open: SettingsPage? = Page;
        if (Open != null) {
            PressPageKey(Open, Event);
            return true;
        }
        if (Panel()?.KeyPressed(Event.key(), Event.modifiers()) == true) return true;
        if (Event.key() == InputConstants.KEY_ESCAPE && Panel()?.CloseOverlay() == true) return true;
        if (SearchField.Focused) {
            SearchField.KeyPressed(Event.key(), Event.modifiers());
            return true;
        }
        if (Event.key() == InputConstants.KEY_F && Event.hasControlDownWithQuirk()) {
            SearchField.Focused = true;
            return true;
        }
        if (!JiggleKeys.OPEN_MENU.matches(Event)) return super.keyPressed(Event);
        onClose();
        return true;
    }

    override fun onClose() {
        if (ClosedAt != null) return;
        CloseFrom = Opacity;
        ClosedAt = System.nanoTime();
    }

    override fun isPauseScreen(): Boolean {
        return false;
    }

    private fun Panel(): TabPanel? {
        if (Query.isNotBlank()) return null;
        return if (ShowDemo) Demo else Panels[Selected];
    }

    private fun Current(): Int {
        return if (ShowDemo) 0 else Selected;
    }

    private fun BuildPanels(): Map<Int, TabPanel> {
        return TABS.mapValues {
            Entry: Map.Entry<Int, List<String>> -> TabPanel(BuildTabs(Entry.key, Entry.value));
        };
    }

    private fun BuildTabs(Category: Int, Names: List<String>): Map<String, WidgetList> {
        return Names.associateWith {
            Name: String -> WidgetList(ModuleManager.MODULES.filter {
                Module: Module -> Module.Category == Category && Module.Tab == Name;
            }.map(::Card), MODULE_COLUMNS, true);
        };
    }

    private fun Card(Module: Module): SettingRow {
        val Widget: ModuleWidget = ModuleWidget(Module.Enabled, {
            Value: Boolean -> Module.Enabled = Value;
        }, Module.Settings().isNotEmpty()) {
            ShowPage(SettingsPage(Module.Name, Module.Settings()));
        };
        val Row: SettingRow = SettingRow.Fixed(Module.Name, Widget, ModuleWidget.WIDTH, ModuleWidget.HEIGHT);
        Row.Dangerous = Module.Dangerous;
        return Row;
    }

    private fun ItemAt(PointX: Double, PointY: Double): SidebarItem? {
        return Items.firstOrNull {
            Item: SidebarItem -> Item.Bounds.Contains(PointX, PointY);
        };
    }

    private fun ShowRows() {
        val Wanted: String = Query.trim();
        val Gap: Int = ToGuiPixels(GAP);
        val Height: Int = ToGuiPixels(SEARCH_HEIGHT);
        Panels = BuildPanels();
        Shown = if (Wanted.isEmpty()) listOf() else ModuleManager.MODULES.map(::ModuleRow).filter {
            Row: ModuleRow -> Row.Matches(Wanted) || Items.getOrNull(Row.Category)?.Name?.contains(Wanted, true) == true;
        };
        Shown.forEachIndexed {
            Index: Int, Row: ModuleRow -> Row.Bounds = Box(Main.Left + Gap, Main.Top + Gap + (Height + Gap / 2) * Index, Main.Width - Gap * 2, Height);
        };
    }

    private fun PressRow(Row: ModuleRow, PointX: Double, PointY: Double) {
        Row.PressSwitch(PointX, PointY);
        if (Row.PressGear(PointX, PointY)) ShowPage(SettingsPage(Row.Label, Row.Settings()));
    }

    private fun ShowPage(Next: SettingsPage?) {
        SearchField.Focused = false;
        Panel()?.Blur();
        Page?.Blur();
        Page = Next;
        OpenedAt = System.nanoTime();
    }

    private fun PressPageKey(Open: SettingsPage, Event: KeyEvent) {
        if (Open.KeyPressed(Event.key(), Event.modifiers())) return;
        if (Event.key() == InputConstants.KEY_ESCAPE && Open.CloseOverlay()) return;
        if (JiggleKeys.OPEN_MENU.matches(Event)) onClose();
        if (Event.key() == InputConstants.KEY_ESCAPE) ShowPage(null);
    }

    private fun RowAt(PointX: Double, PointY: Double): ModuleRow? {
        return Shown.firstOrNull {
            Row: ModuleRow -> Row.Bounds.Contains(PointX, PointY);
        };
    }

    private fun DrawEmptyText(Graphics: GuiGraphicsExtractor) {
        val Text: String = if (Query.isBlank()) EMPTY_TEXT else NO_RESULTS_TEXT;
        val CenterX: Float = RenderUtil.ToRealPixels(Main.Left + Main.Width / 2.0).toFloat();
        val CenterY: Float = RenderUtil.ToRealPixels(Main.Top + Main.Height / 2.0).toFloat();
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.CenteredText(Graphics, font, Text, CenterX, CenterY, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun Animate() {
        val Since: Long? = ClosedAt;
        if (Since == null) {
            val Progress: Float = AnimationUtil.SecondsSince(OpenedAt) / OPEN_SECONDS;
            Opacity = AnimationUtil.EaseOutCubic(Progress);
            Zoom = OPEN_SCALE + (1.0f - OPEN_SCALE) * AnimationUtil.EaseOutBack(Progress);
            return;
        }
        val Progress: Float = (AnimationUtil.SecondsSince(Since) / CLOSE_SECONDS).coerceIn(0.0f, 1.0f);
        Opacity = CloseFrom * (1.0f - Progress);
        Zoom = 1.0f - (1.0f - CLOSE_SCALE) * Progress;
    }

    private fun UpdateHover(Hovered: Boolean) {
        CloseHover = AnimationUtil.Approach(CloseHover, if (Hovered) 1.0f else 0.0f, HOVER_RATE, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
    }

    private fun BeginZoom(Graphics: GuiGraphicsExtractor) {
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(width / 2.0f, height / 2.0f);
        Graphics.pose().scale(Zoom, Zoom);
        Graphics.pose().translate(-width / 2.0f, -height / 2.0f);
    }

    private fun DrawTitle(Graphics: GuiGraphicsExtractor) {
        val CenterX: Float = RenderUtil.ToRealPixels(Sidebar.Left + Sidebar.Width / 2.0).toFloat();
        val TitleY: Float = RenderUtil.ToRealPixels(Search.Top + Search.Height.toDouble() * TITLE_CENTER).toFloat();
        val VersionY: Float = RenderUtil.ToRealPixels(Search.Top + Search.Height.toDouble() * VERSION_CENTER).toFloat();
        val Status: Component = VersionChecker.Status();
        RenderUtil.BeginHighResolution(Graphics);
        PlasmaUtil.CenteredText(Graphics, font, JiggleClient.NAME, CenterX, TitleY, Opacity, RenderUtil.TextScale() * TITLE_GROWTH);
        RenderUtil.BeginCenteredText(Graphics, font, Status.string, CenterX, VersionY, RenderUtil.TextScale() * VERSION_SHRINK);
        Graphics.text(font, Status, 0, 0, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opacity), false);
        Graphics.pose().popMatrix();
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun DrawIcon(Graphics: GuiGraphicsExtractor, Icon: Identifier, IconSize: Int, CenterX: Double, Row: Box, Color: Int) {
        val Scaled: Int = RenderUtil.ScalePixels(IconSize);
        val Size: Int = Scaled + (RenderUtil.ToRealPixels(Row.Height.toDouble()) - Scaled) % 2;
        val Left: Int = RenderUtil.ToRealPixels(CenterX) - Size / 2;
        val Top: Int = RenderUtil.ToRealPixels(Row.Top + Row.Height / 2.0) - Size / 2;
        RenderUtil.BeginHighResolution(Graphics);
        Textures.Draw(Graphics, Icon, Left, Top, 0.0f, 0.0f, Size, Size, Size, Size, RenderUtil.WithAlpha(Color, Opacity));
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / minecraft.window.guiScale;
    }
}
