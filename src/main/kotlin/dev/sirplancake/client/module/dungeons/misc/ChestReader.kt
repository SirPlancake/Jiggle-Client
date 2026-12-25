package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.profile.Market;
import dev.sirplancake.client.util.HypixelUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.inventory.Slot;

class ChestReward(val Name: String, val Worth: Double?);

class ChestLoot(val Place: Slot, val Name: String, val Rewards: List<ChestReward>, val Cost: Double, val Feather: Double, val NeedsKey: Boolean, val Closed: Boolean) {
    val Profit: Double = Rewards.sumOf {
        Reward: ChestReward -> Reward.Worth ?: 0.0;
    } - Cost - Feather;
    val Unsure: Boolean = Rewards.any {
        Reward: ChestReward -> Reward.Worth == null;
    };
}

class ChestReader(private val Prices: Market, private val Instantly: Boolean, private val CountEssence: Boolean) {
    companion object {
        private const val CONTENTS: String = "Contents";
        private const val COST: String = "Cost";
        private const val KEY: String = "Dungeon Chest Key";
        private const val FEATHER: String = "Kismet Feather";
        private const val REROLLED: String = "You already rerolled a chest!";
        private const val ESSENCE: String = " Essence";
        private const val EPIC_CODE: String = "§5";
        private val COINS: Regex = Regex("([\\d,]+) Coins");
        private val AMOUNT: Regex = Regex("(.+?)(?: x([\\d,]+))?");
        private val BOOK: Regex = Regex("Enchanted Book \\((.+)\\)");
        private val PET: Regex = Regex("\\[Lvl 1] (.+)");
        private val STARS: Regex = Regex("[ ✪]+$");
        private val CLOSED: Set<String> = setOf("Already opened!", "Can't open another chest!");
        private val EPIC: TextColor? = TextColor.fromLegacyFormat(ChatFormatting.DARK_PURPLE);
    }

    val KeyPrice: Double = Buying(KEY);

    fun UsedFeather(Places: List<Slot>): Double {
        val Rerolled: Boolean = Places.any {
            Place: Slot -> REROLLED in Texts(Lore(Place));
        };
        return if (Rerolled) Buying(FEATHER) else 0.0;
    }

    fun Read(Place: Slot, Name: String, Feather: Double): ChestLoot? {
        val Lore: List<Component> = Lore(Place);
        val Lines: List<String> = Texts(Lore);
        val From: Int = Lines.indexOf(CONTENTS);
        val Until: Int = Lines.indexOf(COST);
        if (From < 0 || Until < From) return null;
        val Rewards: List<ChestReward> = (From + 1..<Until).mapNotNull {
            Index: Int -> Reward(Lines[Index], Lore[Index]);
        };
        val Costs: List<String> = Lines.drop(Until + 1).takeWhile(String::isNotEmpty);
        val NeedsKey: Boolean = KEY in Costs;
        val Coins: Double = Costs.firstNotNullOfOrNull(COINS::find)?.let(::Amount) ?: 0.0;
        return ChestLoot(Place, Name, Rewards, Coins + (if (NeedsKey) KeyPrice else 0.0), Feather, NeedsKey, Lines.any(CLOSED::contains));
    }

    private fun Lore(Place: Slot): List<Component> {
        return Place.item.get(DataComponents.LORE)?.lines() ?: listOf();
    }

    private fun Texts(Lore: List<Component>): List<String> {
        return Lore.map {
            Line: Component -> HypixelUtil.Clean(Line.string);
        };
    }

    private fun Buying(Name: String): Double {
        val ID: String = Prices.Find(Name) ?: return 0.0;
        return Prices.Price(ID, false) ?: 0.0;
    }

    private fun Reward(Text: String, Line: Component): ChestReward? {
        val Parts: MatchResult = AMOUNT.matchEntire(Text) ?: return null;
        val Name: String = Parts.groupValues[1];
        if (!CountEssence && Name.endsWith(ESSENCE)) return null;
        val Count: Double = if (Parts.groupValues[2].isEmpty()) 1.0 else Amount(Parts, 2);
        return ChestReward(Text, IDOf(Name, Line)?.let {
            ID: String -> Prices.Price(ID, Instantly);
        }?.times(Count));
    }

    private fun IDOf(Name: String, Line: Component): String? {
        val Pet: MatchResult? = PET.matchEntire(Name);
        if (Pet != null) return "LVL_1_" + (if (IsEpic(Line)) "EPIC_" else "LEGENDARY_") + Pet.groupValues[1].uppercase().replace(' ', '_');
        return Prices.Find(BOOK.matchEntire(Name)?.groupValues?.get(1) ?: Name.replace(STARS, ""));
    }

    private fun IsEpic(Line: Component): Boolean {
        return Line.string.contains(EPIC_CODE) || (Line.siblings + Line).any {
            Part: Component -> Part.style.color == EPIC;
        };
    }

    private fun Amount(Found: MatchResult, Group: Int = 1): Double {
        return Found.groupValues[Group].replace(",", "").toDouble();
    }
}