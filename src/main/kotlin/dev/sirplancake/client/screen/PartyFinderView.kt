package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.hypixel.MenuEdit;
import dev.sirplancake.client.util.hypixel.MenuEditor;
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
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

class PartyFinderView(private val IsWaiting: (String) -> Boolean, private val OnEdit: (String, MenuEdit) -> Unit) : CardView() {
    companion object {
        private const val SEARCH_LENGTH: Int = 32;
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
        private const val NO_PARTIES: String = "No parties found.";
        private val ICONS: Map<String, String> = mapOf(FinderItem.QUEUE to "plus", "Refresh" to "refresh", MenuEditor.BACK to "arrow-left", "Your Party" to "users", FinderItem.SETTINGS to "settings", CONFIRM to "check", "De-list Group" to "minus");
    }

    private val SearchHighlight: Transition = Transition();
    private val SearchField: InputWidget = InputWidget("", SEARCH_LENGTH, {
        Letter: Char -> !Letter.isISOControl();
    }, {
        Scroller = Scrollbar();
    });
    private val Fields: MutableMap<String, FinderField> = linkedMapOf();
    private var Menu: FinderMenu? = null;
    private var Picked: Int? = null;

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
            Edit: MenuEdit -> OnEdit(Page, Edit);
        };
        if (Made == null) Fields.remove(Item.Name) else Fields[Item.Name] = Made;
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Edge: Int = ToGuiPixels(EDGE);
        val BarHeight: Int = ToGuiPixels(BAR_HEIGHT);
        val Confirm: FinderItem? = Menu?.Find(CONFIRM);
        Fields.values.forEach(FinderField::Update);
        Begin(Graphics, FinderItem.Shorten(Title()));
        val Main: Box = Box(Content.Left, Search.Bottom, Content.Width, Content.Bottom - Search.Bottom);
        val Dropdown: FinderField? = Fields.values.firstOrNull(FinderField::HasOverlay);
        val PointerX: Int = if (Dropdown == null) MouseX else AWAY;
        DrawSearch(Graphics, PointerX, MouseY);
        DrawClose(Graphics, PointerX, MouseY);
        Aimed = null;
        val SidebarHint: List<String>? = DrawSidebar(Graphics, Box(Sidebar.Left + Edge, Main.Top + Edge, Sidebar.Width - Edge * 2, Main.Height - Edge * 2), PointerX, MouseY);
        val ConfirmHint: List<String>? = Confirm?.let {
            Item: FinderItem -> DrawRow(Graphics, Item, Item.Name, ICONS[Item.Name], Box(Search.Left, Main.Bottom - Edge - BarHeight, Main.Width - Edge * 2, BarHeight), true, PointerX, MouseY, Light = CONFIRM_LIGHT);
        };
        val MainHint: List<String>? = DrawMain(Graphics, if (Confirm == null) Main else Box(Main.Left, Main.Top, Main.Width, Main.Height - Edge - BarHeight), PointerX, MouseY, ::DrawContents);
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

    private fun DrawSidebar(Graphics: GuiGraphicsExtractor, Area: Box, MouseX: Int, MouseY: Int): List<String>? {
        val Height: Int = ToGuiPixels(BAR_HEIGHT);
        val (Pinned: List<FinderItem>, Listed: List<FinderItem>) = (Menu?.Actions ?: listOf()).filterNot {
            Action: FinderItem -> Action.IsClose || Action.Name == CONFIRM || (Action.Name == MenuEditor.BACK && Menu?.Title == PartyFinderModule.TITLE);
        }.partition {
            Action: FinderItem -> Action.Name == FinderItem.SETTINGS;
        };
        var Hint: List<String>? = null;
        (Listed + Pinned).forEachIndexed {
            Index: Int, Action: FinderItem ->
            val Top: Int = if (Action in Pinned) Area.Bottom - Height else Area.Top + (Height + ToGuiPixels(EDGE) / 2) * Index;
            Hint = DrawRow(Graphics, Action, Action.Name, ICONS[Action.Name], Box(Area.Left, Top, Area.Width, Height), Action in Pinned, MouseX, MouseY) ?: Hint;
        };
        return Hint;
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
}
