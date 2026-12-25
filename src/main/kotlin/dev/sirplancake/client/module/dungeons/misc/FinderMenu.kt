package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.hypixel.Terminals;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class FinderItem(val Slot: Int, val Stack: ItemStack) {
    companion object {
        private const val LONG_QUEUE: String = "Start a New Queue";
        const val QUEUE: String = "Start a Queue";
        private const val LONG_SETTINGS: String = "Search Settings";
        const val SETTINGS: String = "Settings";
        private const val EMPTY: String = "None";
        private const val CLICK: String = "Click";
        private val CURRENT: Regex = Regex("Current[^:]*: ?(.*)");
        private val RANGE: Regex = Regex("(\\d+) ?- ?(\\d+)");
        private val LEVEL: Regex = Regex("\\d+");

        fun Shorten(Text: String): String {
            return Text.replace(LONG_QUEUE, QUEUE).replace(LONG_SETTINGS, SETTINGS);
        }

        private fun Colored(Line: Component, Around: Style = Style.EMPTY): String {
            val Look: Style = Line.style.applyTo(Around);
            return CodeOf(Look) + Line.plainCopy().string + Line.siblings.joinToString("") {
                Part: Component -> Colored(Part, Look);
            };
        }

        private fun CodeOf(Look: Style): String {
            val Color: TextColor = Look.color ?: return ChatFormatting.WHITE.toString();
            return (ChatFormatting.entries.firstOrNull {
                Format: ChatFormatting -> TextColor.fromLegacyFormat(Format) == Color;
            } ?: ChatFormatting.WHITE).toString();
        }
    }

    private val Lines: List<Component> = Stack.get(DataComponents.LORE)?.lines() ?: listOf();
    val Name: String = Shorten(HypixelUtil.Clean(Stack.hoverName.string));
    val Lore: List<String> = Lines.map {
        Line: Component -> HypixelUtil.Clean(Line.string);
    };
    val Hint: List<String> = (listOf(Stack.hoverName) + Lines).map {
        Line: Component -> Shorten(Colored(Line));
    };
    val Party: PartyListing? = PartyListing.Read(Name, Lore);
    val IsHead: Boolean = Stack.`is`(Items.PLAYER_HEAD);
    val IsClose: Boolean = Stack.`is`(Items.BARRIER);

    fun Matches(Query: String): Boolean {
        return (Lore + Name + (Party?.Floor ?: "")).any {
            Line: String -> Line.contains(Query, true);
        };
    }

    fun Current(): String? {
        val Index: Int = Lore.indexOfFirst(CURRENT::matches);
        if (Index < 0) return null;
        return CURRENT.matchEntire(Lore[Index])?.groupValues?.get(1)?.ifEmpty {
            Lore.drop(Index + 1).takeWhile {
                Line: String -> Line.isNotEmpty() && !Line.startsWith(CLICK);
            }.joinToString(" ");
        };
    }

    fun Values(): List<String> {
        val Value: String = Current() ?: return listOf();
        val Ends: MatchResult? = RANGE.matchEntire(Value);
        if (Ends != null) return Ends.destructured.toList();
        if (Value.trimEnd('!') == EMPTY) return listOf("");
        if ("Level" in Name) return listOfNotNull(LEVEL.find(Value)?.value);
        return listOf(if ("Note" in Name) Value.removeSuffix(".") else Value);
    }
}

class FinderMenu(val Title: String, Stacks: List<ItemStack>) {
    companion object {
        private const val KUUDRA: String = "Kuudra";
        private val KUUDRA_FILTERS: List<String> = listOf("Tier:", "Combat Level:");
    }

    private val Items: List<FinderItem> = Stacks.mapIndexed(::FinderItem).filter {
        Item: FinderItem -> !Item.Stack.isEmpty && Item.Name.isNotEmpty() && Terminals.Path(Item.Stack) != Terminals.BORDER_PANE;
    };
    val Contents: List<FinderItem> = Items.filter {
        Item: FinderItem -> Item.Slot < Stacks.size - Terminals.ROW;
    };
    val Actions: List<FinderItem> = Items - Contents.toSet();
    val IsKuudra: Boolean = Actions.any {
        Item: FinderItem -> Item.Lore.any {
            Line: String -> KUUDRA in Line || KUUDRA_FILTERS.any(Line::startsWith);
        };
    };

    fun At(Slot: Int): FinderItem? {
        return Items.firstOrNull {
            Item: FinderItem -> Item.Slot == Slot;
        };
    }

    fun Find(Name: String): FinderItem? {
        return Items.firstOrNull {
            Item: FinderItem -> Item.Name.equals(Name, true);
        };
    }
}
