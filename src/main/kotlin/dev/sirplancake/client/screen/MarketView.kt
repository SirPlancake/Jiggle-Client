package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.module.misc.other.MarketDraft;
import dev.sirplancake.client.module.misc.other.MarketItem;
import dev.sirplancake.client.module.misc.other.MarketMenu;
import dev.sirplancake.client.module.misc.other.MarketNumber;
import dev.sirplancake.client.module.misc.other.MarketPress;
import dev.sirplancake.client.module.misc.other.MarketWish;
import dev.sirplancake.client.screen.CardPainter.Companion.GAP;
import dev.sirplancake.client.screen.CardPainter.Companion.PADDING;
import dev.sirplancake.client.screen.CardPainter.Companion.SMALL;
import dev.sirplancake.client.screen.profile.WorthSlot;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.MenuEdit;
import dev.sirplancake.client.util.hypixel.Terminals;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.ARGB;

class MarketView(private val Name: String, private val StartsForm: Boolean, private val Durations: () -> List<String>, private val OnEdit: (String, MenuEdit) -> Unit) : CardView() {
    companion object {
        private const val SEARCH: String = "Search";
        private const val BAG: String = "Your Inventory";
        private const val HOTBAR: String = "Hotbar";
        private const val AUCTION: String = "Auction";
        private const val TYPE: String = "Type";
        private const val DURATION: String = "Duration";
        private const val MISREAD: String = "Try 500 or 2.5m";
        private const val NO_ITEM: String = "No Item";
        private const val PICK: String = "Pick one on the right";
        private const val RETURN: String = "Click to take it back";
        private const val NOTHING: String = "There is nothing here.";
        private const val SLOT_SIZE: Int = 48;
        private const val HEADING_LIFT: Int = 6;
        private const val LARGEST_SLOT: Int = 96;
        private const val FULL_PAGE: Int = 24;
        private const val TALLEST: Float = 1.25f;
        private const val ICON_SHARE: Float = 0.68f;
        private const val PRICE_HEIGHT: Int = 24;
        private const val PAGE_SIZE: Int = 44;
        private const val PAGE_ICON: Int = 20;
        private const val CARD_COLUMNS: Int = 2;
        private const val CARD_HEIGHT: Int = 46;
        private const val CARD_ICON: Int = 32;
        private const val LINE_HEIGHT: Int = 19;
        private const val TOOL_COLUMNS: Int = 4;
        private const val TOOL_ICON: Int = 24;
        private const val TOOL_PADDING: Int = 10;
        private const val FORM_WIDTH: Int = 290;
        private const val FIELD_HEIGHT: Int = 40;
        private const val LABEL_HEIGHT: Int = 24;
        private const val SLOT_GAP: Int = 6;
        private const val PICK_HEIGHT: Int = 62;
        private const val CREATE_BIN: String = "Create BIN Auction";
        private const val BIN: String = "Create BIN";
        private val ICONS: Map<String, String> = mapOf(MarketMenu.BACK to "arrow-left", "Weapons" to "swords", "Armor" to "shield", "Accessories" to "gem", "Consumables" to "flask", "Blocks" to "box", "Tools & Misc" to "pickaxe", "Cosmetics" to "sparkles");
    }

    private val SearchHover: Transition = Transition();
    private var Menu: MarketMenu? = null;
    private var Tools: List<MarketItem> = listOf();
    private var Selects: Map<String, MarketSelect> = mapOf();
    private var Forced: Int? = null;
    private var Wish: MarketWish? = null;
    private var Picked: MarketPress? = null;
    private var Form: MarketForm? = null;
    private var Switched: MarketPress? = null;

    fun Show(Next: MarketMenu) {
        if (Next.Title != Menu?.Title) {
            Scroller = Scrollbar();
            Wish = null;
        }
        Menu = Next;
        val Draft: MarketDraft? = Next.Draft;
        val Old: MarketForm? = Form;
        if (Draft != null && Old?.Shows(Draft) == true) Old.Draft = Draft else ResetForm();
    }

    fun ResetForm() {
        val Old: MarketForm? = Form;
        Form = Menu?.Draft?.let {
            Draft: MarketDraft -> MarketForm(Draft, Durations(), {
                Edit: MenuEdit -> OnEdit(Menu?.Title.orEmpty(), Edit);
            }, ::Switch);
        };
        if (Old == null) return;
        if (Form == null) Old.Price.Focused = false else Form?.Resume(Old);
    }

    fun Leave() {
        Form?.Price?.Focused = false;
    }

    fun KeyPressed(Event: KeyEvent): Boolean {
        return Form?.KeyPressed(Event) == true;
    }

    fun Type(Text: String): Boolean {
        val Price: InputWidget = Form?.Price ?: return false;
        Price.CharTyped(Text);
        return Price.Focused;
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Edge: Int = ToGuiPixels(EDGE);
        val IsForm: Boolean = Form != null || (Menu == null && StartsForm);
        Begin(Graphics, if (IsForm) null else Name);
        val Main: Box = Box(Search.Left, Search.Bottom + Edge, Content.Width - Edge * 2, Content.Bottom - Search.Bottom - Edge * 2);
        Main.DrawSection(Graphics, Motion.Opacity);
        Aimed = null;
        Forced = null;
        RefreshSelects();
        val Open: SelectWidget? = Opened();
        val PointerX: Int = if (Open == null) MouseX else AWAY;
        val SearchHint: List<String>? = DrawBar(Graphics, PointerX, MouseY);
        DrawClose(Graphics, PointerX, MouseY);
        val SidebarHint: List<String>? = if (IsForm) null else DrawSidebar(Graphics, Box(Sidebar.Left + Edge, Main.Top, Sidebar.Width - Edge * 2, Main.Height), PointerX, MouseY);
        val MainHint: List<String>? = DrawMain(Graphics, Main, PointerX, MouseY, ::DrawContents);
        Picked = Aimed?.let(::ItemAt)?.let {
            Item: MarketItem -> MarketPress(Item, Forced);
        };
        if (Open != null) DrawList(Graphics, Open, MouseX, MouseY);
        Motion.End(Graphics);
        (if (Open == null) Lists() + listOfNotNull(Form?.Price) else listOf(Open)).firstNotNullOfOrNull {
            Widget: BaseWidget -> Widget.Cursor(Real(MouseX), Real(MouseY));
        }?.let(Graphics::requestCursor);
        if (Picked != null || Scroller.Over(MouseX.toDouble(), MouseY.toDouble())) Graphics.requestCursor(CursorTypes.POINTING_HAND);
        Tooltip.Draw(Graphics, SearchHint ?: SidebarHint ?: MainHint, Real(MouseX), Real(MouseY));
    }

    fun Press(MouseX: Double, MouseY: Double): MarketPress? {
        val X: Int = RenderUtil.ToRealPixels(MouseX);
        val Y: Int = RenderUtil.ToRealPixels(MouseY);
        val Open: SelectWidget? = Opened();
        if (Open == null && Form?.PressPrice(X, Y) == true) return null;
        Switched = null;
        val Pressed: Boolean = (if (Open == null) Lists() else listOf(Open)).any {
            Widget: SelectWidget -> Widget.MouseClicked(X, Y);
        };
        if (Switched != null) return Switched;
        if (Pressed || Open != null || Scroller.Press(MouseX, MouseY)) return null;
        if (Picked != null) Wish = null;
        return Picked;
    }

    fun NextStep(): MarketPress? {
        val Goal: MarketWish = Wish ?: return null;
        val Filter: MarketItem? = Menu?.Filters?.firstOrNull {
            Item: MarketItem -> Item.Name == Goal.Filter;
        };
        if (Goal.IsOver(Filter)) Wish = null;
        return Wish?.Next(Filter);
    }

    fun Stepped(Item: MarketItem) {
        Wish?.Clicked(Item);
    }

    private fun RefreshSelects() {
        Selects = Menu?.Filters.orEmpty().filter {
            Item: MarketItem -> Item.Choice != null;
        }.associate {
            Item: MarketItem ->
            val Goal: String? = Wish?.takeIf {
                Each: MarketWish -> Each.Filter == Item.Name;
            }?.Option;
            val Choice: String = Goal ?: Item.Choice.orEmpty();
            val Old: MarketSelect? = Selects[Item.Name]?.takeIf {
                Each: MarketSelect -> Each.Options == Item.Options && Each.Choice == Choice;
            };
            Item.Name to (Old ?: MarketSelect(Item.Options, Choice) {
                Option: String -> Wish = MarketWish(Item.Name, Option);
            });
        };
    }

    private fun Opened(): SelectWidget? {
        return Lists().firstOrNull(SelectWidget::HasOverlay);
    }

    private fun Lists(): List<SelectWidget> {
        return Selects.values.map(MarketSelect::Widget) + listOfNotNull(Form?.Type, Form?.Duration);
    }

    private fun Switch() {
        Switched = Form?.Draft?.Switch?.let {
            Item: MarketItem -> MarketPress(Item, Terminals.LEFT_BUTTON);
        };
        if (Switched == null) ResetForm();
    }

    private fun DrawList(Graphics: GuiGraphicsExtractor, Open: SelectWidget, MouseX: Int, MouseY: Int) {
        Graphics.nextStratum();
        RenderUtil.BeginHighResolution(Graphics);
        Open.RenderOverlay(Graphics, Real(MouseX), Real(MouseY));
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun ItemAt(Slot: Int): MarketItem? {
        return Menu?.At(Slot);
    }

    private fun DrawBar(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int): List<String>? {
        val Button: MarketItem? = Menu?.Search;
        val Hovered: Boolean = Button != null && Search.Contains(MouseX.toDouble(), MouseY.toDouble());
        val Progress: Float = SearchHover.Toward(Hovered);
        val Inset: Int = RenderUtil.ScalePixels(EDGE);
        val IconWidth: Int = RenderUtil.ScalePixels(SEARCH_ICON);
        val Scale: Float = RenderUtil.TextScale();
        val Top: Int = Real(Search.Top) + (Real(Search.Height) - RenderUtil.TextHeight(Scale)) / 2;
        val Muted: Int = RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Motion.Opacity);
        val Bright: Int = RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Motion.Opacity);
        Search.DrawSection(Graphics, Motion.Opacity, ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Progress, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        RenderUtil.BeginHighResolution(Graphics);
        if (Button == null) {
            RenderUtil.Text(Graphics, Menu?.Title ?: LOADING, Real(Search.Left) + Inset, Top, Bright, Scale);
        } else {
            RenderUtil.Icon(Graphics, "search", Real(Search.Left) + Inset, Real(Search.Top), IconWidth, Real(Search.Height), SEARCH_ICON, Muted);
            RenderUtil.Text(Graphics, Menu?.Query ?: SEARCH, Real(Search.Left) + Inset * 2 + IconWidth, Top, if (Menu?.Query == null) Muted else Bright, Scale);
        }
        RenderUtil.EndHighResolution(Graphics);
        if (!Hovered) return null;
        Aimed = Button.Slot;
        return Button.Hint;
    }

    private fun DrawSidebar(Graphics: GuiGraphicsExtractor, Area: Box, MouseX: Int, MouseY: Int): List<String>? {
        val Shown: MarketMenu = Menu ?: return null;
        val Height: Int = ToGuiPixels(BAR_HEIGHT);
        val Step: Int = Height + ToGuiPixels(EDGE) / 2;
        val Room: Int = (Area.Height + Step - Height) / Step - if (Shown.Back == null) 0 else 1;
        val Listed: List<MarketItem> = Shown.Categories + Shown.Links;
        Tools = Shown.Filters + Listed.drop(Room);
        val Hints: List<List<String>?> = Listed.take(Room).mapIndexed {
            Index: Int, Item: MarketItem -> DrawRow(Graphics, Item, Short(Item), ICONS[Item.Name], Box(Area.Left, Area.Top + Step * Index, Area.Width, Height), false, MouseX, MouseY, Item.Selected);
        };
        val BackHint: List<String>? = Shown.Back?.let {
            Item: MarketItem -> DrawRow(Graphics, Item, Item.Name, ICONS[Item.Name], Box(Area.Left, Area.Bottom - Height, Area.Width, Height), true, MouseX, MouseY);
        };
        return BackHint ?: Hints.firstNotNullOfOrNull {
            Hint: List<String>? -> Hint;
        };
    }

    private fun DrawContents(Painter: CardPainter): Int {
        val Shown: MarketMenu = Menu ?: return Painter.Message(LOADING);
        Form?.let {
            Open: MarketForm -> return DrawForm(Painter, Shown, Open);
        };
        val HasPages: Boolean = Shown.Previous != null || Shown.Next != null;
        val ToolHeight: Int = CardHeight(1);
        val Reset: MarketItem? = Tools.firstOrNull {
            Item: MarketItem -> Item.Name == MarketMenu.RESET;
        };
        val Wide: List<MarketItem> = Tools.filter {
            Item: MarketItem -> Item != Reset;
        };
        val Bottom: Int = Painter.Height - (if (Tools.isEmpty()) 0 else maxOf(1, (Wide.size + TOOL_COLUMNS - 1) / TOOL_COLUMNS) * (ToolHeight + GAP)) - (if (HasPages) PAGE_SIZE + GAP else 0);
        val Height: Int = CardHeight(Shown.Cards.maxOfOrNull {
            Item: MarketItem -> Item.Facts.size;
        } ?: 0);
        var Y: Int = Painter.Grid(Shown.Cards, CARD_COLUMNS, Height, 0) {
            Item: MarketItem, X: Int, Top: Int, Width: Int -> DrawCard(Painter, Item, Item.Facts, X, Top, Width, Height, CARD_ICON, PADDING);
        };
        if (Shown.Goods.isNotEmpty()) Y = DrawGoods(Painter, Shown, Y, Bottom);
        if (Shown.Goods.isEmpty() && Shown.Cards.isEmpty()) Painter.Message(NOTHING);
        if (Tools.isNotEmpty() || HasPages) Y = maxOf(Y, Bottom + GAP);
        if (HasPages) Y = DrawPages(Painter, Shown, Y);
        if (Reset != null) DrawReset(Painter, Reset, Painter.Width - ToolHeight, Y, ToolHeight);
        val AfterTools: Int = Painter.Grid(Wide, Wide.size.coerceIn(1, TOOL_COLUMNS), ToolHeight, Y, if (Reset == null) Painter.Width else Painter.Width - ToolHeight - GAP) {
            Item: MarketItem, X: Int, Top: Int, Width: Int -> DrawTool(Painter, Item, X, Top, Width, ToolHeight);
        };
        Y = if (Tools.isEmpty()) Y else maxOf(AfterTools, Y + ToolHeight + GAP);
        return Y - GAP;
    }

    private fun DrawForm(Painter: CardPainter, Shown: MarketMenu, Open: MarketForm): Int {
        val Draft: MarketDraft = Open.Draft;
        val Left: Int = PADDING;
        val Room: Int = FORM_WIDTH - PADDING * 2;
        val BagLeft: Int = FORM_WIDTH + GAP;
        val Buttons: Int = Painter.Height - PADDING - FIELD_HEIGHT;
        val BackWidth: Int = (Room - GAP) * 2 / 5;
        Painter.Card(0, 0, FORM_WIDTH, Painter.Height, Color = ThemeUtil.SURFACE);
        Painter.Card(BagLeft, 0, Painter.Width - BagLeft, Painter.Height, Color = ThemeUtil.SURFACE);
        var Y: Int = Painter.Heading(AUCTION, GAP, HEADING_LIFT, Left);
        DrawChosen(Painter, Draft, Left, Y, Room);
        Y += PICK_HEIGHT + GAP;
        Y = DrawField(Painter, TYPE, Open.Type, Left, Y, Room);
        if (Open.Misread) Painter.TextRight(MISREAD, Left + Room, Y + LABEL_HEIGHT / 2, ThemeUtil.OUTDATED, SMALL);
        Y = DrawField(Painter, Draft.PriceName, Open.Price, Left, Y, Room);
        DrawField(Painter, DURATION, Open.Duration, Left, Y, Room);
        Shown.Back?.let {
            Item: MarketItem -> DrawAction(Painter, Item, true, Left, Buttons, BackWidth);
        };
        DrawAction(Painter, Draft.Submit, Draft.HasItem, Left + BackWidth + GAP, Buttons, Room - BackWidth - GAP);
        DrawBag(Painter, Shown.Bag, BagLeft + PADDING, Painter.Width - BagLeft - PADDING * 2);
        return Painter.Height;
    }

    private fun DrawField(Painter: CardPainter, Label: String, Widget: BaseWidget, X: Int, Y: Int, Width: Int): Int {
        Painter.Text(Label, X, Y + LABEL_HEIGHT / 2, ThemeUtil.MUTED_FOREGROUND, SMALL);
        Painter.Place(Widget, X, Y + LABEL_HEIGHT, Width, FIELD_HEIGHT);
        return Y + LABEL_HEIGHT + FIELD_HEIGHT + TOOL_PADDING;
    }

    private fun DrawChosen(Painter: CardPainter, Draft: MarketDraft, X: Int, Y: Int, Width: Int) {
        val Chosen: MarketItem? = Draft.Chosen.takeIf {
            _: MarketItem? -> Draft.HasItem;
        };
        val TextLeft: Int = X + PADDING + CARD_ICON + GAP;
        val Room: Int = X + Width - PADDING - TextLeft;
        val Name: String = Chosen?.Hint?.drop(1)?.firstOrNull {
            Line: String -> HypixelUtil.Clean(Line).isNotEmpty();
        } ?: NO_ITEM;
        if (Chosen == null) Painter.Card(X, Y, Width, PICK_HEIGHT) else DrawBox(Painter, Chosen, X, Y, Width, PICK_HEIGHT);
        if (Chosen == null) Painter.Icon("box", X + PADDING, Y + (PICK_HEIGHT - CARD_ICON) / 2, CARD_ICON, TOOL_ICON, ThemeUtil.MUTED_FOREGROUND) else Painter.Item(Chosen.Stack, X + PADDING, Y + (PICK_HEIGHT - CARD_ICON) / 2, CARD_ICON);
        Painter.Text(Painter.Fit(HypixelUtil.Clean(Name), Room), TextLeft, Y + PICK_HEIGHT / 2 - TOOL_PADDING, if (Chosen == null) ThemeUtil.FOREGROUND else WorthSlot.NameColor(Name));
        Painter.Text(Painter.Fit(if (Chosen == null) PICK else RETURN, Room, SMALL), TextLeft, Y + PICK_HEIGHT / 2 + TOOL_PADDING, ThemeUtil.MUTED_FOREGROUND, SMALL);
    }

    private fun DrawAction(Painter: CardPainter, Item: MarketItem, Ready: Boolean, X: Int, Y: Int, Width: Int) {
        val Name: String = Short(Item);
        val NameSize: Float = ((Width - PADDING).toFloat() / Painter.TextWidth(Name)).coerceIn(SMALL, 1.0f);
        if (Ready) DrawBox(Painter, Item, X, Y, Width, FIELD_HEIGHT) else Painter.Card(X, Y, Width, FIELD_HEIGHT);
        Painter.TextMiddle(Painter.Fit(Name, Width - PADDING, NameSize), X + Width / 2, Y + FIELD_HEIGHT / 2, if (Ready) ThemeUtil.FOREGROUND else ThemeUtil.MUTED_FOREGROUND, NameSize);
    }

    private fun DrawBox(Painter: CardPainter, Item: MarketItem, X: Int, Y: Int, Width: Int, Height: Int) {
        Painter.Button(X, Y, Width, Height, false) {
        };
        Painter.Explain(X, Y, Width, Height) {
            Aim(Item);
        };
    }

    private fun DrawReset(Painter: CardPainter, Item: MarketItem, X: Int, Y: Int, Size: Int) {
        Painter.Button(X, Y, Size, Size, false) {
        };
        Painter.Explain(X, Y, Size, Size) {
            Aim(Item);
        };
        Painter.Icon("refresh", X, Y, Size, TOOL_ICON);
    }

    private fun DrawTool(Painter: CardPainter, Item: MarketItem, X: Int, Y: Int, Width: Int, Height: Int) {
        val Select: MarketSelect? = Selects[Item.Name];
        if (Select == null) {
            DrawCard(Painter, Item, listOf(), X, Y, Width, Height, TOOL_ICON, TOOL_PADDING);
            return;
        }
        Painter.Bind(Select.Widget, X, Y, Width, Height);
        Painter.Button(X, Y, Width, Height, Select.Widget.HasOverlay()) {
        };
        DrawLabel(Painter, Item, listOf(Select.Choice), X, Y, Width - PAGE_ICON - TOOL_PADDING, Height, TOOL_ICON, TOOL_PADDING, Select.Color ?: ThemeUtil.MUTED_FOREGROUND);
        Painter.Icon("chevron-down", X + Width - TOOL_PADDING - PAGE_ICON, Y + (Height - PAGE_ICON) / 2, PAGE_ICON, PAGE_ICON, ThemeUtil.MUTED_FOREGROUND);
    }

    private fun DrawPages(Painter: CardPainter, Shown: MarketMenu, Y: Int): Int {
        DrawArrow(Painter, Shown.Previous, "chevron-left", 0, Y);
        DrawArrow(Painter, Shown.Next, "chevron-right", Painter.Width - PAGE_SIZE, Y);
        val Widths: List<Int> = Shown.Numbers.map {
            Number: MarketNumber -> maxOf(PAGE_SIZE, Painter.TextWidth(Number.Text) + PADDING * 2);
        };
        var X: Int = (Painter.Width - Widths.sum() - GAP * (Widths.size - 1)) / 2;
        Shown.Numbers.forEachIndexed {
            Index: Int, Number: MarketNumber ->
            val Width: Int = Widths[Index];
            if (Number.Current) Painter.Card(X, Y, Width, PAGE_SIZE, ThemeUtil.ACCENT, ThemeUtil.HOVER_SURFACE);
            if (Number.Target != null) DrawPageButton(Painter, Number.Target, X, Y, Width);
            Painter.TextMiddle(Number.Text, X + Width / 2, Y + PAGE_SIZE / 2, if (Number.Current) ThemeUtil.FOREGROUND else ThemeUtil.MUTED_FOREGROUND);
            X += Width + GAP;
        };
        return Y + PAGE_SIZE + GAP;
    }

    private fun DrawArrow(Painter: CardPainter, Item: MarketItem?, Icon: String, X: Int, Y: Int) {
        if (Item == null) Painter.Card(X, Y, PAGE_SIZE, PAGE_SIZE) else DrawPageButton(Painter, MarketPress(Item), X, Y, PAGE_SIZE);
        Painter.Icon(Icon, X, Y, PAGE_SIZE, PAGE_ICON, if (Item == null) ThemeUtil.BORDER else ThemeUtil.FOREGROUND);
    }

    private fun DrawPageButton(Painter: CardPainter, Target: MarketPress, X: Int, Y: Int, Width: Int) {
        Painter.Button(X, Y, Width, PAGE_SIZE, false) {
        };
        Painter.Explain(X, Y, Width, PAGE_SIZE) {
            Forced = Target.Button;
            Aim(Target.Item);
        };
    }

    private fun DrawCard(Painter: CardPainter, Item: MarketItem, Lines: List<String>, X: Int, Y: Int, Width: Int, Height: Int, IconSize: Int, Padding: Int) {
        DrawBox(Painter, Item, X, Y, Width, Height);
        DrawLabel(Painter, Item, Lines, X, Y, Width, Height, IconSize, Padding);
    }

    private fun DrawLabel(Painter: CardPainter, Item: MarketItem, Lines: List<String>, X: Int, Y: Int, Width: Int, Height: Int, IconSize: Int, Padding: Int, LineColor: Int = ThemeUtil.MUTED_FOREGROUND) {
        val TextLeft: Int = X + Padding + IconSize + GAP;
        val Room: Int = X + Width - Padding - TextLeft;
        val First: Int = Y + (Height - LINE_HEIGHT * Lines.size) / 2;
        Painter.Item(Item.Stack, X + Padding, Y + (Height - IconSize) / 2, IconSize);
        Painter.Text(Painter.Fit(Short(Item), Room), TextLeft, First);
        Lines.forEachIndexed {
            Index: Int, Line: String -> Painter.Text(Painter.Fit(Line, Room, SMALL), TextLeft, First + LINE_HEIGHT * (Index + 1), LineColor, SMALL);
        };
    }

    private fun DrawGoods(Painter: CardPainter, Shown: MarketMenu, Y: Int, Bottom: Int): Int {
        val Top: Int = Painter.Heading(Shown.Heading, Y, HEADING_LIFT);
        val Columns: Int = (Painter.Width / LARGEST_SLOT..(Painter.Width + GAP) / (SLOT_SIZE + GAP)).maxBy {
            Count: Int -> minOf(SlotWidth(Painter, Count), SlotHeight(Painter, Shown, Count, Bottom - Top) - PRICE_HEIGHT);
        };
        val Height: Int = SlotHeight(Painter, Shown, Columns, Bottom - Top);
        return Painter.Grid(Shown.Goods, Columns, Height, Top) {
            Item: MarketItem, X: Int, SlotTop: Int, _: Int -> DrawGood(Painter, Item, X, SlotTop, SlotWidth(Painter, Columns), Height);
        };
    }

    private fun SlotWidth(Painter: CardPainter, Columns: Int): Int {
        return (Painter.Width + GAP) / Columns - GAP;
    }

    private fun SlotHeight(Painter: CardPainter, Shown: MarketMenu, Columns: Int, Room: Int): Int {
        val Rows: Int = (maxOf(Shown.Goods.size, FULL_PAGE) + Columns - 1) / Columns;
        return ((Room + GAP) / Rows - GAP).coerceIn(SLOT_SIZE, maxOf(SLOT_SIZE, (SlotWidth(Painter, Columns) * TALLEST).toInt()));
    }

    private fun DrawGood(Painter: CardPainter, Item: MarketItem, X: Int, Y: Int, Width: Int, Height: Int) {
        val Price: String? = Item.Price?.let(NumberUtil::Brief);
        val Foot: Int = if (Price == null) 0 else PRICE_HEIGHT;
        val IconSize: Int = (minOf(Width, Height - PRICE_HEIGHT) * ICON_SHARE).toInt();
        Painter.Slot(Item.Stack, Item.Stack.count, WorthSlot.NameColor(Item.Hint.first()), X, Y, Width, null, Height, IconSize, Foot) {
            Aim(Item);
        };
        if (Price != null) Painter.TextMiddle(Price, X + Width / 2, Y + Height - PRICE_HEIGHT / 2 - 2);
    }

    private fun DrawBag(Painter: CardPainter, Items: List<MarketItem>, Left: Int, Across: Int) {
        val Size: Int = (Across + SLOT_GAP) / Terminals.ROW - SLOT_GAP;
        val Bottom: Int = Painter.Height - PADDING - Size;
        val Top: Int = Painter.Heading(BAG, GAP, HEADING_LIFT, Left);
        Painter.Heading(HOTBAR, Bottom - Top + GAP, HEADING_LIFT, Left);
        Items.dropLast(Terminals.ROW).chunked(Terminals.ROW).forEachIndexed {
            Row: Int, Slots: List<MarketItem> -> DrawSlots(Painter, Slots, Left, Top + Row * (Size + GAP), Across, Size);
        };
        DrawSlots(Painter, Items.takeLast(Terminals.ROW), Left, Bottom, Across, Size);
    }

    private fun DrawSlots(Painter: CardPainter, Items: List<MarketItem>, Left: Int, Y: Int, Across: Int, Size: Int) {
        Items.forEachIndexed {
            Index: Int, Item: MarketItem ->
            val X: Int = Left + (Across - Size) * Index / (Terminals.ROW - 1);
            if (Item.Stack.isEmpty) Painter.Card(X, Y, Size, Size) else Painter.Slot(Item.Stack, Item.Stack.count, WorthSlot.NameColor(Item.Hint.first()), X, Y, Size, null, IconSize = (Size * ICON_SHARE).toInt()) {
                Aim(Item);
            };
        };
    }

    private fun Aim(Item: MarketItem): List<String> {
        Aimed = Item.Slot;
        return Item.Hint;
    }

    private fun Short(Item: MarketItem): String {
        return if (Item.Name == CREATE_BIN) BIN else Item.Name;
    }

    private fun CardHeight(Lines: Int): Int {
        return CARD_HEIGHT + LINE_HEIGHT * maxOf(Lines - 1, 0) + if (Lines > 0) TOOL_PADDING else 0;
    }
}
