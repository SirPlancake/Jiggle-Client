package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.hypixel.MenuItem;
import dev.sirplancake.client.util.hypixel.Terminals;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items.BARRIER;

class MarketItem(Slot: Int, Stack: ItemStack) : MenuItem(Slot, Stack) {
    companion object {
        private const val POINTER: String = "▶";
        private const val CLICK: String = "Click";
        private const val CURRENT: String = "Currently";
        private const val MOST_FACTS: Int = 3;
        private const val INSPECT: String = "Click to inspect!";
        private val FACT: Regex = Regex("[A-Z][^:]{2,28}: .+|- .+");
        private val PRICE: Regex = Regex("(?:Buy it now|Starting bid|Top bid): ([\\d,]+(?:\\.\\d+)?) coins?");
        private val HIDDEN: Regex = Regex("And (\\d+) more.*");
        private val TIERS: List<String> = listOf("No filter", "Common", "Uncommon", "Rare", "Epic", "Legendary", "Mythic", "Divine", "Special", "Very Special", "Ultimate");
        private val BACKWARDS: Regex = Regex("(?i)right[- ]click.*backwards?.*");
    }

    val Selected: Boolean = Lore.any {
        Line: String -> Line.startsWith(CURRENT);
    };
    val IsGood: Boolean = INSPECT in Lore || (HasID() && Lore.none {
        Line: String -> Line.startsWith(CLICK);
    });
    private val Pointed: Int = Hint.indexOfFirst {
        Line: String -> POINTER in Line;
    };
    val Choice: String? = Hint.getOrNull(Pointed)?.let(HypixelUtil::Clean);
    val Options: List<String> = if (Choice == null) listOf() else Listed(Lore.take(Pointed).takeLastWhile(String::isNotEmpty) + Lore.drop(Pointed).takeWhile(String::isNotEmpty));
    val Price: Double? = Lore.mapNotNull(PRICE::matchEntire).lastOrNull()?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull();
    val Facts: List<String> = Lore.filter(FACT::matches).take(MOST_FACTS).takeIf {
        Found: List<String> -> Found.isNotEmpty() && !Name.endsWith(":");
    } ?: listOfNotNull(Lore.firstOrNull(String::isNotEmpty)?.takeUnless {
        Line: String -> Line.startsWith(CLICK);
    });

    private fun Listed(Lines: List<String>): List<String> {
        val Seen: List<String> = Lines.filterNot(HIDDEN::matches);
        val Missing: Int = Lines.firstNotNullOfOrNull(HIDDEN::matchEntire)?.groupValues?.get(1)?.toInt() ?: 0;
        return if (Missing > 0 && Seen.size + Missing == TIERS.size && TIERS.containsAll(Seen)) TIERS else Seen;
    }

    fun ButtonTo(Option: String): Int {
        val Forward: Int = Math.floorMod(Options.indexOf(Option) - Options.indexOf(Choice), Options.size);
        return if (Forward * 2 > Options.size && Lore.any(BACKWARDS::matches)) Terminals.RIGHT_BUTTON else Terminals.LEFT_BUTTON;
    }

    private fun HasID(): Boolean {
        return Stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.contains("id") == true;
    }
}

class MarketMenu(val Title: String, Stacks: List<ItemStack>, Size: Int) {
    companion object {
        const val RESET: String = "Reset Settings";
        const val BACK: String = "Go Back";
        private const val SEARCH: String = "Search";
        private const val CLOSE: String = "Close";
        private const val FEWEST_CATEGORIES: Int = 4;
        private const val QUOTE: Char = '"';
        private const val RESULTS: String = "Search Results";
        private const val ITEMS: String = "Items";
        private val LASTS: Regex = Regex("(\\d+) (Hour|Day)s?");
        private const val DAY_HOURS: Int = 24;
        private const val PREVIOUS: String = "Previous Page";
        private const val NEXT: String = "Next Page";
    }

    private val Items: List<MarketItem> = Stacks.take(Size).mapIndexed(::MarketItem).filter {
        Item: MarketItem -> !Item.Stack.isEmpty && Item.Name.isNotEmpty() && Terminals.Path(Item.Stack) != Terminals.BORDER_PANE && !IsClose(Item);
    };
    private val Bottom: List<MarketItem> = Items.filter {
        Item: MarketItem -> Item.Slot >= Size - Terminals.ROW;
    };
    val Search: MarketItem? = Find(SEARCH);
    val Back: MarketItem? = Find(BACK);
    val Previous: MarketItem? = Find(PREVIOUS);
    val Next: MarketItem? = Find(NEXT);
    val Numbers: List<MarketNumber> = MarketNumber.Of(Previous, Next);
    private val Column: List<MarketItem> = Items.filter {
        Item: MarketItem -> Item.Slot % Terminals.ROW == 0 && Item !in setOf(Search, Back, Previous, Next);
    };
    val Categories: List<MarketItem> = if (Column.size >= FEWEST_CATEGORIES) Column else listOf();
    val Filters: List<MarketItem> = Bottom.filter {
        Item: MarketItem -> Item !in Categories && (Item.Choice != null || Item.Name == RESET);
    };
    val Links: List<MarketItem> = Bottom - setOfNotNull(Search, Back, Previous, Next) - Categories.toSet() - Filters.toSet();
    private val Contents: List<MarketItem> = Items - Bottom.toSet() - Categories.toSet();
    val Goods: List<MarketItem> = Contents.filter(MarketItem::IsGood);
    val Cards: List<MarketItem> = Contents - Goods.toSet();
    val Bag: List<MarketItem> = Stacks.drop(Size).mapIndexed {
        Index: Int, Stack: ItemStack -> MarketItem(Size + Index, Stack);
    };
    val Draft: MarketDraft? = if (Bag.isEmpty()) null else MarketDraft.Of(Title, Contents, Links);
    val Query: String? = if (QUOTE in Title) Title.substringAfter(QUOTE).removeSuffix(QUOTE.toString()) else null;
    val Heading: String = if (Query != null) RESULTS else Categories.firstOrNull(MarketItem::Selected)?.Name ?: ITEMS;

    fun Named(Text: String): MarketItem? {
        val Wanted: Int? = Hours(Text);
        return Items.firstOrNull {
            Item: MarketItem -> Item.Name == Text || Item.Name.startsWith(Text + ": ");
        } ?: Items.firstOrNull {
            Item: MarketItem -> Wanted != null && Hours(Item.Name) == Wanted;
        };
    }

    fun Durations(): List<String> {
        return Items.map(MarketItem::Name).filter {
            Name: String -> Hours(Name) != null;
        };
    }

    private fun Hours(Text: String): Int? {
        val Found: MatchResult = LASTS.matchEntire(Text) ?: return null;
        return Found.groupValues[1].toInt() * if (Found.groupValues[2] == "Day") DAY_HOURS else 1;
    }

    fun At(Slot: Int): MarketItem? {
        return (Items + Bag).firstOrNull {
            Item: MarketItem -> Item.Slot == Slot;
        };
    }

    private fun Find(Name: String): MarketItem? {
        return Bottom.firstOrNull {
            Item: MarketItem -> Item.Name == Name;
        };
    }

    private fun IsClose(Item: MarketItem): Boolean {
        return Item.Stack.`is`(BARRIER) && Item.Name == CLOSE;
    }
}
