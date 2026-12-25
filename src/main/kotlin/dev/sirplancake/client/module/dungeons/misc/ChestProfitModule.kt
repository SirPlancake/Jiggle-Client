package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.mixin.ContainerScreenAccessor;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.profile.Market;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.Terminals;
import dev.sirplancake.client.version.Slots;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.Slot;
import kotlin.math.abs;
import kotlin.math.roundToInt;

object ChestProfitModule : Module {
    private const val SELL_OFFER: String = "Sell Offer";
    private const val INSTANT_SELL: String = "Instant Sell";
    private const val LEFT: String = "Left Of Menu";
    private const val RIGHT: String = "Right Of Menu";
    private const val TITLE: String = "In Title";
    private const val LOADING: String = "Loading prices...";
    private const val TITLE_LOADING: String = "Loading...";
    private const val TITLE_PROBLEM: String = "No prices";
    private const val LONG_NAME: String = "Catacombs - ";
    private const val MENU_WIDTH: Int = 176;
    private const val TITLE_X: Int = 8;
    private const val TITLE_GAP: Int = 4;
    private const val LIGHT_TITLE: Int = 128;
    private const val TITLE_PROFIT: Int = 0xFF15803D.toInt();
    private const val TITLE_LOSS: Int = 0xFFB91C1C.toInt();
    private const val SLOT_SIZE: Int = 16;
    private const val GAP: Int = 14;
    private const val PADDING: Int = 14;
    private const val RADIUS: Int = 6;
    private const val COLUMN_GAP: Int = 16;
    private const val TEXT_HEIGHT: Int = 7;
    private const val ROW_STEP: Int = 11;
    private const val MARK_OPACITY: Float = 0.5f;
    private const val SECOND_BEST: Int = 0xFFFACC15.toInt();
    private val TIER: Regex = Regex("(Wood|Gold|Diamond|Emerald|Obsidian|Bedrock)(?: Chest)?");
    private val RUN: Regex = Regex("(?:Master )?Catacombs - .+");
    private val LINE: Row = Row("", "", 0, 0);

    override val ID: String = "chest_profit";
    override val Name: String = "Chest Profit";
    override val Description: String = "Shows what's in your dungeon reward chests, what it sells for and which chests are worth opening, both after a run and at Croesus.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override val Added: String = "1.1.0";
    override var Enabled: Boolean = false;
    private val Selling: StringSetting = StringSetting("selling", SELL_OFFER);
    private val Place: StringSetting = StringSetting("place", TITLE);
    private val CountEssence: BooleanSetting = BooleanSetting("count_essence", true);
    private val CountKismet: BooleanSetting = BooleanSetting("count_kismet", true);
    private val MarkBest: BooleanSetting = BooleanSetting("mark_best", true);
    override val Stored: List<Setting<*>> = listOf(Selling, Place, CountEssence, CountKismet, MarkBest);

    private class Row(val Label: String, val Value: String, val LabelColor: Int, val ValueColor: Int);

    private class Panel(val Menu: ContainerScreen, val Rows: List<Row>, val Total: Row = Rows.first(), val Marks: Map<Slot, Int> = mapOf());

    private var Shown: Panel? = null;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Prices" to listOf(
            SettingRows.Choice("Bazaar Price", Selling, listOf(SELL_OFFER, INSTANT_SELL)),
            SettingRows.Toggle("Count Essence", CountEssence),
            SettingRows.Toggle("Count Used Kismet Feather", CountKismet)
        ), "Look" to listOf(
            SettingRows.Choice("Show Profit", Place, listOf(TITLE, LEFT, RIGHT)),
            SettingRows.Toggle("Mark Best Chests", MarkBest)
        ));
    }

    @JvmStatic
    fun Draw(Open: AbstractContainerScreen<*>, Graphics: GuiGraphicsExtractor) {
        val View: Panel = Shown ?: return;
        if (View.Menu !== Open) return;
        val Menu: ContainerScreenAccessor = Open as ContainerScreenAccessor;
        for ((Marked: Slot, Color: Int) in View.Marks) {
            val X: Int = Menu.LeftPos() + Marked.x;
            val Y: Int = Menu.TopPos() + Marked.y;
            Graphics.fill(X, Y, X + SLOT_SIZE, Y + SLOT_SIZE, RenderUtil.WithAlpha(Color, MARK_OPACITY));
        }
        if (Place.Value == TITLE) return;
        RenderUtil.BeginHighResolution(Graphics);
        DrawPanel(View.Rows, Menu, Graphics);
        RenderUtil.EndHighResolution(Graphics);
    }

    @JvmStatic
    fun DrawTitle(Open: AbstractContainerScreen<*>, Graphics: GuiGraphicsExtractor, Title: Component, X: Int, Y: Int, Color: Int): Component {
        val View: Panel = Shown ?: return Title;
        if (View.Menu !== Open || Place.Value != TITLE) return Title;
        val TextFont: Font = Minecraft.getInstance().font;
        val Text: String = View.Total.Value.ifEmpty {
            if (Market.Problem == null) TITLE_LOADING else TITLE_PROBLEM;
        };
        val Left: Int = MENU_WIDTH - TITLE_X - TextFont.width(Text);
        val Light: Boolean = ARGB.green(Color) >= LIGHT_TITLE;
        val TextColor: Int = if (View.Total.Value.isEmpty()) Color else if (Light) View.Total.ValueColor else if (Text.startsWith("-")) TITLE_LOSS else TITLE_PROFIT;
        Graphics.text(TextFont, Text, Left, Y, TextColor, Light);
        return listOf(Title, Component.literal(Title.string.replace(LONG_NAME, ""))).firstOrNull {
            Name: Component -> X + TextFont.width(Name) + TITLE_GAP <= Left;
        } ?: Component.empty();
    }

    private fun Tick(Game: Minecraft) {
        val Open: Screen? = Game.gui.screen();
        Shown = if (Enabled && Open is ContainerScreen && HypixelUtil.IsSkyBlock()) Read(Open) else null;
    }

    private fun Read(Open: ContainerScreen): Panel? {
        val Title: String = Terminals.TitleOf(Open);
        val Tier: String? = TIER.matchEntire(Title)?.groupValues?.get(1);
        if (Tier == null && !RUN.matches(Title)) return null;
        val Prices: Market = Market.Latest() ?: return Panel(Open, listOf(Row(Market.Problem ?: LOADING, "", ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND)));
        val Reader: ChestReader = ChestReader(Prices, Selling.Value == INSTANT_SELL, CountEssence.Value);
        val Feather: Double = if (Tier != null && CountKismet.Value) Reader.UsedFeather(Open.menu.slots) else 0.0;
        val Chests: List<ChestLoot> = Open.menu.slots.mapNotNull {
            Entry: Slot -> Reader.Read(Entry, Tier ?: HypixelUtil.Clean(Entry.item.hoverName.string), Feather);
        }.sortedByDescending(ChestLoot::Profit);
        if (Chests.isEmpty()) return null;
        if (Tier != null) return Panel(Open, Details(Chests.first()));
        val Marks: Map<Slot, Int> = Marks(Chests, Reader.KeyPrice);
        val Hovered: Slot? = Slots.Hovered(Open);
        val Focus: ChestLoot = Chests.firstOrNull {
            Chest: ChestLoot -> Chest.Place == Hovered;
        } ?: Chests.first();
        return Panel(Open, Chests.map {
            Chest: ChestLoot -> Total(Chest, Marks[Chest.Place] ?: if (Chest.Closed) ThemeUtil.MUTED_FOREGROUND else ThemeUtil.FOREGROUND);
        } + LINE + Details(Focus), Total(Focus, 0), if (MarkBest.Value) Marks else mapOf());
    }

    private fun Marks(Chests: List<ChestLoot>, KeyPrice: Double): Map<Slot, Int> {
        val Left: List<ChestLoot> = Chests.filter {
            Chest: ChestLoot -> !Chest.Closed && Chest.Profit > 0.0;
        };
        val Marks: MutableMap<Slot, Int> = HashMap();
        Left.firstOrNull()?.let {
            Best: ChestLoot -> Marks[Best.Place] = ThemeUtil.LATEST;
        };
        val Second: ChestLoot = Left.getOrNull(1) ?: return Marks;
        if (Chests.none(ChestLoot::Closed) && Second.Profit > KeyPrice) Marks[Second.Place] = SECOND_BEST;
        return Marks;
    }

    private fun Details(Chest: ChestLoot): List<Row> {
        val Cost: String = if (Chest.Cost == 0.0) "Free" else "-" + NumberUtil.Short(Chest.Cost);
        val Feather: List<Row> = if (Chest.Feather == 0.0) listOf() else listOf(Row("Kismet Feather", "-" + NumberUtil.Short(Chest.Feather), ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND));
        return listOf(Total(Chest, ThemeUtil.FOREGROUND)) + Chest.Rewards.sortedByDescending {
            Reward: ChestReward -> Reward.Worth ?: Double.MAX_VALUE;
        }.map {
            Reward: ChestReward -> Row(Reward.Name, Reward.Worth?.let(NumberUtil::Short) ?: "?", ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND);
        } + Row(if (Chest.NeedsKey) "Cost with key" else "Cost", Cost, ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND) + Feather;
    }

    private fun Total(Chest: ChestLoot, Color: Int): Row {
        val Sign: String = if (Chest.Profit < 0.0) "-" else "+";
        val Value: String = Sign + NumberUtil.Short(abs(Chest.Profit)) + if (Chest.Unsure) "?" else "";
        return Row(Chest.Name, Value, Color, if (Chest.Profit < 0.0) ThemeUtil.OUTDATED else ThemeUtil.LATEST);
    }

    private fun DrawPanel(Rows: List<Row>, Menu: ContainerScreenAccessor, Graphics: GuiGraphicsExtractor) {
        val Game: Minecraft = Minecraft.getInstance();
        val Gap: Int = RenderUtil.ScalePixels(GAP);
        val Padding: Int = RenderUtil.ScalePixels(PADDING);
        val OnLeft: Boolean = Place.Value != RIGHT;
        val Edge: Int = RenderUtil.ToRealPixels(Menu.LeftPos() + (if (OnLeft) 0.0 else MENU_WIDTH.toDouble()));
        val Room: Int = (if (OnLeft) Edge else Game.window.width - Edge) - Gap * 2 - Padding * 2;
        val FullWidth: Int = Rows.maxOf {
            Entry: Row -> Game.font.width(Entry.Label) + (if (Entry.Value.isEmpty()) 0 else COLUMN_GAP + Game.font.width(Entry.Value));
        };
        val FullHeight: Int = TEXT_HEIGHT + ROW_STEP * (Rows.size - 1);
        val Scale: Float = minOf(RenderUtil.TextScale(), Room / FullWidth.toFloat(), (Game.window.height - Gap * 2 - Padding * 2) / FullHeight.toFloat());
        if (Scale <= 0.0f) return;
        val Width: Int = (FullWidth * Scale).roundToInt() + Padding * 2;
        val Height: Int = (FullHeight * Scale).roundToInt() + Padding * 2;
        val Left: Int = if (OnLeft) Edge - Gap - Width else Edge + Gap;
        val Top: Int = minOf(RenderUtil.ToRealPixels(Menu.TopPos().toDouble()), Game.window.height - Gap - Height).coerceAtLeast(Gap);
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Width, Top + Height, RenderUtil.ScalePixels(RADIUS), ThemeUtil.BORDER, ThemeUtil.CARD);
        Rows.forEachIndexed {
            Index: Int, Entry: Row -> DrawRow(Graphics, Entry, Left + Padding, Left + Width - Padding, Top + Padding + (ROW_STEP * Index * Scale).roundToInt(), Scale);
        };
    }

    private fun DrawRow(Graphics: GuiGraphicsExtractor, Entry: Row, Left: Int, Right: Int, Top: Int, Scale: Float) {
        if (Entry === LINE) {
            val Middle: Int = Top + RenderUtil.TextHeight(Scale) / 2;
            Graphics.fill(Left, Middle, Right, Middle + 1, ThemeUtil.BORDER);
            return;
        }
        RenderUtil.Text(Graphics, Entry.Label, Left, Top, Entry.LabelColor, Scale);
        RenderUtil.Text(Graphics, Entry.Value, Right - RenderUtil.TextWidth(Entry.Value, Scale), Top, Entry.ValueColor, Scale);
    }
}