package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.module.dungeons.misc.FinderEdit;
import dev.sirplancake.client.module.dungeons.misc.FinderEditor;
import dev.sirplancake.client.module.dungeons.misc.FinderItem;
import dev.sirplancake.client.module.dungeons.misc.FinderMenu;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.dungeons.misc.PartyListing;
import dev.sirplancake.client.module.dungeons.misc.PartyMember;
import dev.sirplancake.client.screen.CardPainter.Companion.GAP;
import dev.sirplancake.client.screen.CardPainter.Companion.PADDING;
import dev.sirplancake.client.screen.CardPainter.Companion.SMALL;
import dev.sirplancake.client.screen.profile.ProfileIcons;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.PlasmaUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import kotlin.math.ceil;
import kotlin.math.roundToInt;

class PartyFinderView(private val IsWaiting: (String) -> Boolean, private val OnEdit: (String, FinderEdit) -> Unit) {
    companion object {
        private const val CANVAS_WIDTH: Int = 990;
        private const val CANVAS_HEIGHT: Int = 576;
        private const val SIDEBAR_WIDTH: Int = 234;
        private const val EDGE: Int = 14;
        private const val GUTTER: Int = 6;
        private const val BAR_HEIGHT: Int = 48;
        private const val TITLE_GROWTH: Float = 1.4f;
        private const val SEARCH_ICON: Int = 20;
        private const val CLOSE_ICON: Int = 28;
        private const val SEARCH_LENGTH: Int = 32;
        private const val AWAY: Int = -1;
        private const val SCROLL_STEP: Int = 60;
        private const val COLUMNS: Int = 2;
        private const val OPTION_HEIGHT: Int = 64;
        private const val OPTION_ICON: Int = 32;
        private const val LINE_OFFSET: Int = 11;
        private const val FIELD_HEIGHT: Int = 96;
        private const val FIELD_ICON: Int = 24;
        private const val FIELD_LABEL: Int = 26;
        private const val FIELD_TOP: Int = 48;
        private const val FIELD_BOX: Int = 36;
        private const val PARTY_HEIGHT: Int = 122;
        private const val PARTY_ICON: Int = 34;
        private const val PARTY_NAME: Int = 22;
        private const val PARTY_NOTE: Int = 43;
        private const val PARTY_LINE: Int = 19;
        private const val MEMBER_TOP: Int = 78;
        private const val MEMBER_HEIGHT: Int = 32;
        private const val MEMBER_GAP: Int = 6;
        private const val MEMBER_ICON: Int = 18;
        private const val MEMBER_EDGE: Int = 5;
        private const val CONFIRM_LIGHT: Float = 0.6f;
        private const val CONFIRM: String = "Confirm Group";
        private const val SEARCH: String = "Search";
        private const val NO_RESULTS: String = "Nothing matches your search.";
        private const val LOADING: String = "Loading...";
        private const val NO_PARTIES: String = "No parties found.";
        private const val OTHER_ICON: String = "grid";
        private val ICONS: Map<String, String> = mapOf(FinderItem.QUEUE to "plus", "Refresh" to "refresh", FinderEditor.BACK to "arrow-left", "Your Party" to "users", FinderItem.SETTINGS to "settings", CONFIRM to "check", "De-list Group" to "minus");
    }

    private val Motion: ScreenMotion = ScreenMotion();
    private val Tooltip: MenuTooltip = MenuTooltip();
    private val SearchHighlight: Transition = Transition();
    private val CloseHover: Transition = Transition();
    private val SearchField: InputWidget = InputWidget("", SEARCH_LENGTH, {
        Letter: Char -> !Letter.isISOControl();
    }, {
        Scroller = Scrollbar();
    });
    private val Rows: MutableMap<String, SidebarItem> = mutableMapOf();
    private val Fields: MutableMap<String, FinderField> = linkedMapOf();
    private var Search: Box = Box(0, 0, 0, 0);
    private var Close: Box = Box(0, 0, 0, 0);
    private var Scroller: Scrollbar = Scrollbar();
    private var ContentHeight: Int = 0;
    private var Menu: FinderMenu? = null;
    private var Picked: Int? = null;
    private var Aimed: Int? = null;

    fun Show(Next: FinderMenu) {
        if (Next.Title != Menu?.Title) {
            SearchField.SetText("");
            SearchField.Focused = false;
            Scroller = Scrollbar();
            Clear();
        }
        Menu = Next;
        Next.Contents.forEach(::Fill);
    }

    fun Title(): String {
        return Menu?.Title ?: PartyFinderModule.TITLE;
    }

    fun NameOf(Slot: Int): String? {
        return Menu?.At(Slot)?.Name;
    }

    fun Refocus() {
        SearchField.Refocus();
        Fields.values.forEach(FinderField::Refocus);
    }

    fun Reset() {
        Clear();
        Menu?.let(::Show);
    }

    private fun Clear() {
        Fields.values.forEach(FinderField::Drop);
        Fields.clear();
    }

    private fun Fill(Item: FinderItem) {
        val Old: FinderField? = Fields[Item.Name];
        if (Old != null && (Old.IsActive() || IsWaiting(Item.Name) || Old.Shows(Item.Values()))) return;
        val Page: String = Title();
        val Made: FinderField? = FinderField.Of(Page, Item) {
            Edit: FinderEdit -> OnEdit(Page, Edit);
        };
        if (Made == null) Fields.remove(Item.Name) else Fields[Item.Name] = Made;
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Width: Int = Graphics.guiWidth();
        val Height: Int = Graphics.guiHeight();
        val Edge: Int = ToGuiPixels(EDGE);
        val CanvasWidth: Int = minOf(ToGuiPixels(CANVAS_WIDTH), Width);
        val CanvasHeight: Int = minOf(ToGuiPixels(CANVAS_HEIGHT), Height);
        val Canvas: Box = Box((Width - CanvasWidth) / 2, (Height - CanvasHeight) / 2, CanvasWidth, CanvasHeight);
        val Sidebar: Box = Box(Canvas.Left + Edge, Canvas.Top + Edge, ToGuiPixels(SIDEBAR_WIDTH), Canvas.Height - Edge * 2);
        val Content: Box = Box(Sidebar.Right + Edge, Sidebar.Top, Canvas.Right - Sidebar.Right - Edge * 2, Sidebar.Height);
        val BarHeight: Int = ToGuiPixels(BAR_HEIGHT);
        Close = Box(Content.Right - Edge - BarHeight, Content.Top + Edge, BarHeight, BarHeight);
        Search = Box(Content.Left + Edge, Close.Top, Close.Left - Content.Left - Edge * 2, BarHeight);
        val Main: Box = Box(Content.Left, Search.Bottom, Content.Width, Content.Bottom - Search.Bottom);
        val Confirm: FinderItem? = Menu?.Find(CONFIRM);
        Motion.Update();
        Fields.values.forEach(FinderField::Update);
        Graphics.fill(0, 0, Width, Height, RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Motion.Opacity));
        Motion.Begin(Graphics, Width, Height);
        Canvas.Draw(Graphics, Motion.Opacity);
        Sidebar.DrawSection(Graphics, Motion.Opacity);
        Content.DrawSection(Graphics, Motion.Opacity);
        DrawTitle(Graphics, Box(Sidebar.Left + Edge, Search.Top, Sidebar.Width - Edge * 2, BarHeight));
        val Dropdown: FinderField? = Fields.values.firstOrNull(FinderField::HasOverlay);
        val PointerX: Int = if (Dropdown == null) MouseX else AWAY;
        DrawSearch(Graphics, PointerX, MouseY);
        DrawClose(Graphics, PointerX, MouseY);
        Aimed = null;
        val SidebarHint: List<String>? = DrawSidebar(Graphics, Box(Sidebar.Left + Edge, Main.Top + Edge, Sidebar.Width - Edge * 2, Main.Height - Edge * 2), PointerX, MouseY);
        val ConfirmHint: List<String>? = Confirm?.let {
            Item: FinderItem -> DrawRow(Graphics, Item, Box(Search.Left, Main.Bottom - Edge - BarHeight, Main.Width - Edge * 2, BarHeight), true, PointerX, MouseY);
        };
        val MainHint: List<String>? = DrawMain(Graphics, if (Confirm == null) Main else Box(Main.Left, Main.Top, Main.Width, Main.Height - Edge - BarHeight), PointerX, MouseY);
        Picked = Aimed;
        if (Dropdown != null) DrawDropdown(Graphics, Dropdown, MouseX, MouseY);
        Motion.End(Graphics);
        Fields.values.flatMap(FinderField::Widgets).firstNotNullOfOrNull {
            Widget: BaseWidget -> if (Dropdown == null || Widget.HasOverlay()) Widget.Cursor(Real(MouseX), Real(MouseY)) else null;
        }?.let(Graphics::requestCursor);
        if (Picked != null || Scroller.Over(MouseX.toDouble(), MouseY.toDouble())) Graphics.requestCursor(CursorTypes.POINTING_HAND);
        Tooltip.Draw(Graphics, SidebarHint ?: ConfirmHint ?: MainHint, Real(MouseX), Real(MouseY));
    }

    fun Press(MouseX: Double, MouseY: Double): Int? {
        val Dropdown: FinderField? = Fields.values.firstOrNull(FinderField::HasOverlay);
        if (Dropdown != null) {
            Dropdown.Press(RenderUtil.ToRealPixels(MouseX), RenderUtil.ToRealPixels(MouseY));
            return null;
        }
        SearchField.Focused = Search.Contains(MouseX, MouseY);
        Fields.values.forEach {
            Field: FinderField -> Field.Press(RenderUtil.ToRealPixels(MouseX), RenderUtil.ToRealPixels(MouseY));
        };
        if (SearchField.Focused) SearchField.MouseClicked(RenderUtil.ToRealPixels(MouseX), RenderUtil.ToRealPixels(MouseY));
        if (Scroller.Press(MouseX, MouseY)) return null;
        val IsAction: Boolean = Menu?.Actions?.any {
            Action: FinderItem -> Action.Slot == Picked;
        } == true;
        if (IsAction) Scroller = Scrollbar();
        return Picked;
    }

    fun OverClose(MouseX: Double, MouseY: Double): Boolean {
        return Close.Contains(MouseX, MouseY);
    }

    fun KeyPressed(Event: KeyEvent): Boolean {
        if (!SearchField.Focused) {
            return Fields.values.any {
                Field: FinderField -> Field.KeyPressed(Event);
            };
        }
        SearchField.KeyPressed(Event.key(), Event.modifiers());
        return true;
    }

    fun Type(Text: String): Boolean {
        if (SearchField.Focused) SearchField.CharTyped(Text);
        Fields.values.forEach {
            Field: FinderField -> Field.Type(Text);
        };
        return SearchField.Focused || Fields.values.any(FinderField::IsTyping);
    }

    fun Release() {
        Scroller.Release();
    }

    fun Scroll(Distance: Double) {
        Scroller.Scroll(-(Distance * ToGuiPixels(SCROLL_STEP)).roundToInt());
    }

    private fun DrawSidebar(Graphics: GuiGraphicsExtractor, Area: Box, MouseX: Int, MouseY: Int): List<String>? {
        val Height: Int = ToGuiPixels(BAR_HEIGHT);
        val (Pinned: List<FinderItem>, Listed: List<FinderItem>) = (Menu?.Actions ?: listOf()).filterNot {
            Action: FinderItem -> Action.IsClose || Action.Name == CONFIRM || (Action.Name == FinderEditor.BACK && Menu?.Title == PartyFinderModule.TITLE);
        }.partition {
            Action: FinderItem -> Action.Name == FinderItem.SETTINGS;
        };
        var Hint: List<String>? = null;
        (Listed + Pinned).forEachIndexed {
            Index: Int, Action: FinderItem ->
            val Top: Int = if (Action in Pinned) Area.Bottom - Height else Area.Top + (Height + ToGuiPixels(EDGE) / 2) * Index;
            Hint = DrawRow(Graphics, Action, Box(Area.Left, Top, Area.Width, Height), Action in Pinned, MouseX, MouseY) ?: Hint;
        };
        return Hint;
    }

    private fun DrawRow(Graphics: GuiGraphicsExtractor, Action: FinderItem, Bounds: Box, Centered: Boolean, MouseX: Int, MouseY: Int): List<String>? {
        val Row: SidebarItem = Rows.getOrPut(Action.Name) {
            SidebarItem(Action.Name, ICONS[Action.Name] ?: OTHER_ICON, Centered, if (Action.Name == CONFIRM) CONFIRM_LIGHT else 0.0f);
        };
        Row.Bounds = Bounds;
        val Hovered: Boolean = Bounds.Contains(MouseX.toDouble(), MouseY.toDouble());
        Row.Draw(Graphics, Hovered, false, Motion.Opacity);
        if (!Hovered) return null;
        Aimed = Action.Slot;
        return Action.Hint;
    }

    private fun DrawTitle(Graphics: GuiGraphicsExtractor, Bar: Box) {
        val Title: String = FinderItem.Shorten(Menu?.Title ?: PartyFinderModule.TITLE);
        val Scale: Float = RenderUtil.TextScale() * TITLE_GROWTH;
        val Shrink: Float = minOf(1.0f, Real(Bar.Width).toFloat() / RenderUtil.TextWidth(Title, Scale));
        RenderUtil.BeginHighResolution(Graphics);
        PlasmaUtil.CenteredText(Graphics, Minecraft.getInstance().font, Title, Real(Bar.Left) + Real(Bar.Width) / 2.0f, Real(Bar.Top) + Real(Bar.Height) / 2.0f, Motion.Opacity, Scale * Shrink);
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun DrawSearch(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val IconWidth: Int = RenderUtil.ScalePixels(SEARCH_ICON);
        val FieldLeft: Int = Real(Search.Left) + RenderUtil.ScalePixels(EDGE) + IconWidth;
        SearchField.Framed = false;
        SearchField.Placeholder = SEARCH;
        SearchField.Opacity = Motion.Opacity;
        SearchField.SetBounds(FieldLeft, Real(Search.Top), Real(Search.Right) - RenderUtil.ScalePixels(EDGE) - FieldLeft, Real(Search.Height));
        Search.DrawSection(Graphics, Motion.Opacity, ARGB.srgbLerp(SearchHighlight.Toward(SearchField.Focused), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND));
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Icon(Graphics, "search", FieldLeft - IconWidth, Real(Search.Top), IconWidth, Real(Search.Height), SEARCH_ICON, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Motion.Opacity));
        SearchField.Render(Graphics, Real(MouseX), Real(MouseY));
        RenderUtil.EndHighResolution(Graphics);
        if (Search.Contains(MouseX.toDouble(), MouseY.toDouble())) Graphics.requestCursor(CursorTypes.IBEAM);
    }

    private fun DrawClose(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Hovered: Boolean = OverClose(MouseX.toDouble(), MouseY.toDouble());
        val Progress: Float = CloseHover.Toward(Hovered);
        Close.DrawSection(Graphics, Motion.Opacity, ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Progress, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Icon(Graphics, "x", Real(Close.Left), Real(Close.Top), Real(Close.Width), Real(Close.Height), CLOSE_ICON, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Motion.Opacity));
        RenderUtil.EndHighResolution(Graphics);
        if (Hovered) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    private fun DrawMain(Graphics: GuiGraphicsExtractor, Main: Box, MouseX: Int, MouseY: Int): List<String>? {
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

    private fun DrawContents(Painter: CardPainter): Int {
        val Shown: FinderMenu = Menu ?: return Painter.Message(LOADING);
        val IsList: Boolean = Shown.Title == PartyFinderModule.TITLE;
        if (IsList && Shown.Contents.none(FinderItem::IsHead)) return Painter.Message(Shown.Contents.firstOrNull()?.Lore?.joinToString(" ")?.trim()?.ifEmpty { null } ?: NO_PARTIES);
        val Found: List<FinderItem> = Shown.Contents.filter {
            Item: FinderItem -> Item.Name != CONFIRM && Item.Matches(SearchField.Text().trim());
        };
        if (Found.isEmpty()) return Painter.Message(NO_RESULTS);
        val Height: Int = if (IsList) PARTY_HEIGHT else if (Fields.isEmpty()) OPTION_HEIGHT else FIELD_HEIGHT;
        return Painter.Grid(Found, COLUMNS, Height, 0) {
            Item: FinderItem, X: Int, Y: Int, Width: Int ->
            val Party: PartyListing? = Item.Party;
            val Field: FinderField? = Fields[Item.Name];
            if (Field != null) {
                DrawField(Painter, Item, Field, X, Y, Width);
                return@Grid;
            }
            DrawButton(Painter, Item, X, Y, Width, Height, Party?.Mine == true);
            if (Party == null) DrawOption(Painter, Item, X, Y, Width, Height) else DrawParty(Painter, Party, X, Y, Width);
        } - GAP;
    }

    private fun DrawButton(Painter: CardPainter, Item: FinderItem, X: Int, Y: Int, Width: Int, Height: Int, Selected: Boolean = false) {
        Painter.Button(X, Y, Width, Height, Selected) {
        };
        Painter.Explain(X, Y, Width, Height) {
            Aimed = Item.Slot;
            val Missing: List<String> = Item.Party?.Missing() ?: listOf();
            if (Missing.isEmpty()) Item.Hint else Item.Hint + "" + ("§7Missing: §e" + Missing.joinToString(", "));
        };
    }

    private fun DrawField(Painter: CardPainter, Item: FinderItem, Field: FinderField, X: Int, Y: Int, Width: Int) {
        val Space: Int = Width - PADDING * 2 + GAP;
        Painter.Card(X, Y, Width, FIELD_HEIGHT);
        Painter.Item(Item.Stack, X + PADDING, Y + FIELD_LABEL - FIELD_ICON / 2, FIELD_ICON);
        Painter.Text(Painter.Fit(Field.Label, Width - PADDING * 2 - FIELD_ICON - GAP), X + PADDING + FIELD_ICON + GAP, Y + FIELD_LABEL);
        Field.Widgets.forEachIndexed {
            Index: Int, Widget: BaseWidget ->
            val Left: Int = Space * Index / Field.Widgets.size;
            Painter.Place(Widget, X + PADDING + Left, Y + FIELD_TOP, Space * (Index + 1) / Field.Widgets.size - GAP - Left, FIELD_BOX);
        };
    }

    private fun DrawDropdown(Graphics: GuiGraphicsExtractor, Field: FinderField, MouseX: Int, MouseY: Int) {
        Graphics.nextStratum();
        RenderUtil.BeginHighResolution(Graphics);
        Field.Widgets.forEach {
            Widget: BaseWidget -> Widget.RenderOverlay(Graphics, Real(MouseX), Real(MouseY));
        };
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun DrawOption(Painter: CardPainter, Item: FinderItem, X: Int, Y: Int, Width: Int, Height: Int) {
        val TextLeft: Int = X + PADDING + OPTION_ICON + GAP;
        val Space: Int = X + Width - PADDING - TextLeft;
        val Middle: Int = Y + Height / 2;
        val Current: String? = Item.Current();
        Painter.Item(Item.Stack, X + PADDING, Middle - OPTION_ICON / 2, OPTION_ICON);
        Painter.Text(Painter.Fit(Item.Name, Space), TextLeft, if (Current == null) Middle else Middle - LINE_OFFSET);
        if (Current != null) Painter.Text(Painter.Fit(Current, Space), TextLeft, Middle + LINE_OFFSET, ThemeUtil.MUTED_FOREGROUND);
    }

    private fun DrawParty(Painter: CardPainter, Party: PartyListing, X: Int, Y: Int, Width: Int) {
        val Icon: ItemStack = Party.Floor?.let(ProfileIcons::Floor) ?: ProfileIcons.Of("catacombs");
        val TextLeft: Int = X + PADDING + PARTY_ICON + GAP;
        val Right: Int = X + Width - PADDING;
        val Needed: String = listOfNotNull(Party.DungeonLevel?.let {
            Level: String -> "Cata " + Level;
        }, Party.ClassLevel?.let {
            Level: String -> "Class " + Level;
        }).joinToString(", ");
        val Blocked: Boolean = Party.Status.isNotEmpty() && !Party.Mine;
        Painter.Item(Icon, X + PADDING, Y + PADDING, PARTY_ICON);
        Painter.Text(Painter.Fit(listOfNotNull(Party.Floor, Party.Leader).joinToString(" "), Right - TextLeft), TextLeft, Y + PARTY_NAME);
        listOf(Party.Status.ifEmpty(Party::Note), Needed).filter(String::isNotEmpty).forEachIndexed {
            Index: Int, Line: String ->
            Painter.Text(Painter.Fit(Line, Right - TextLeft, SMALL), TextLeft, Y + PARTY_NOTE + PARTY_LINE * Index, if (Blocked && Index == 0) ThemeUtil.OUTDATED else ThemeUtil.MUTED_FOREGROUND, SMALL);
        };
        for (Index: Int in 0 until PartyListing.SIZE) {
            val Left: Int = X + PADDING + (Width - PADDING * 2 + MEMBER_GAP) * Index / PartyListing.SIZE;
            DrawMember(Painter, Party.Members.getOrNull(Index), Left, Y + MEMBER_TOP, (Width - PADDING * 2 + MEMBER_GAP) / PartyListing.SIZE - MEMBER_GAP);
        }
    }

    private fun DrawMember(Painter: CardPainter, Member: PartyMember?, X: Int, Y: Int, Width: Int) {
        Painter.Card(X, Y, Width, MEMBER_HEIGHT, Color = ThemeUtil.SURFACE);
        if (Member == null) return;
        Painter.Item(ProfileIcons.Of(Member.Class.lowercase()), X + MEMBER_EDGE, Y + (MEMBER_HEIGHT - MEMBER_ICON) / 2, MEMBER_ICON);
        Painter.TextRight(Member.Level, X + Width - MEMBER_EDGE, Y + MEMBER_HEIGHT / 2, Size = SMALL);
    }

    private fun Paint(Graphics: GuiGraphicsExtractor, Area: Box, Down: Int, Gutter: Int, MouseX: Int, MouseY: Int): CardPainter {
        val Edge: Int = RenderUtil.ScalePixels(EDGE);
        val UnitSize: Float = RenderUtil.TextScale() / 2.0f;
        return CardPainter(Graphics, Real(Area.Left) + Edge, Real(Area.Top - Down) + Edge, ((Real(Area.Width) - Edge * 2 - Gutter) / UnitSize).toInt(), ((Real(Area.Height) - Edge * 2) / UnitSize).toInt(), Motion.Opacity, Real(MouseX), Real(MouseY));
    }

    private fun Real(Value: Int): Int {
        return RenderUtil.ToRealPixels(Value.toDouble());
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / Minecraft.getInstance().window.guiScale;
    }
}
