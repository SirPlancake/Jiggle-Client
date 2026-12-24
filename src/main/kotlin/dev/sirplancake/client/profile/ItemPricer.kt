package dev.sirplancake.client.profile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.util.JsonUtil;
import dev.sirplancake.client.util.NumberUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

class ItemPricer(private val Prices: PriceTable) {
    private class Upgrade(val Attribute: String, val ID: String, val Share: Double);

    companion object {
        private const val BOOK: String = "ENCHANTED_BOOK";
        private const val PET: String = "PET";
        private const val BASE: String = "Base Item";
        private const val SKIN: String = "Skin";
        private const val CAKE: String = "NEW_YEAR_CAKE";
        private const val STARRED: String = "STARRED_";
        private const val EFFICIENCY: String = "efficiency";
        private const val BOOK_EFFICIENCY: Int = 5;
        private const val POTATO_LIMIT: Int = 10;
        private const val PET_LEVEL: Int = 100;
        private const val DRAGON_LEVEL: Int = 200;
        private const val ENCHANT_SHARE: Double = 0.85;
        private const val SILEX_SHARE: Double = 0.7;
        private const val STAR_SHARE: Double = 0.75;
        private const val FUMING_SHARE: Double = 0.6;
        private const val RUNE_SHARE: Double = 0.6;
        private val RUNES: Set<String> = setOf("RUNE", "UNIQUE_RUNE");
        private val SELF_LEVELING: Set<String> = setOf("PROMISING_AXE", "PROMISING_SPADE", "DUNGEONBREAKER");
        private val GROWING: Set<String> = setOf("absorb", "compact", "expertise", "cultivating", "champion", "hecatomb", "toxophilite");
        private val MASTER_STARS: List<String> = listOf("FIRST_MASTER_STAR", "SECOND_MASTER_STAR", "THIRD_MASTER_STAR", "FOURTH_MASTER_STAR", "FIFTH_MASTER_STAR");
        private val JOINED: Regex = Regex("(?<=[a-z])(?=[A-Z])");
        private val GEM_SLOT: Regex = Regex("([A-Z]+)_\\d+");
        private val COUNTED: List<Upgrade> = listOf(
            Upgrade("rarity_upgrades", "RECOMBOBULATOR_3000", 0.8),
            Upgrade("art_of_war_count", "THE_ART_OF_WAR", 0.6),
            Upgrade("artOfPeaceApplied", "THE_ART_OF_PEACE", 0.8),
            Upgrade("jalapeno_count", "JALAPENO_BOOK", 0.8),
            Upgrade("polarvoid", "POLARVOID_BOOK", 1.0),
            Upgrade("wet_book_count", "WET_BOOK", 1.0),
            Upgrade("wood_singularity_count", "WOOD_SINGULARITY", 0.5),
            Upgrade("farming_for_dummies_count", "FARMING_FOR_DUMMIES", 0.5),
            Upgrade("tuned_transmission", "TRANSMISSION_TUNER", 0.7),
            Upgrade("mana_disintegrator_count", "MANA_DISINTEGRATOR", 0.8),
            Upgrade("ethermerge", "ETHERWARP_CONDUIT", 1.0),
            Upgrade("ethermerge", "ETHERWARP_MERGER", 1.0)
        );
        private val NAMED: List<Upgrade> = listOf(
            Upgrade("talisman_enrichment", "TALISMAN_ENRICHMENT_", 0.5),
            Upgrade("dye_item", "", 0.9),
            Upgrade("power_ability_scroll", "", 0.5),
            Upgrade("drill_part_engine", "", 1.0),
            Upgrade("drill_part_fuel_tank", "", 1.0),
            Upgrade("drill_part_upgrade_module", "", 1.0)
        );
        private val REFORGES: Map<String, String> = mapOf(
            "withered" to "WITHER_BLOOD", "fabled" to "DRAGON_CLAW", "ancient" to "PRECURSOR_GEAR", "renowned" to "DRAGON_HORN", "necrotic" to "NECROMANCER_BROOCH", "giant" to "GIANT_TOOTH",
            "spiked" to "DRAGON_SCALE", "loving" to "RED_SCARF", "jaded" to "JADERALD", "suspicious" to "SUSPICIOUS_VIAL", "gilded" to "MIDAS_JEWEL", "warped" to "AOTE_STONE",
            "aote_stone" to "AOTE_STONE", "submerged" to "DEEP_SEA_ORB", "auspicious" to "ROCK_GEMSTONE", "fleet" to "DIAMONITE", "mithraic" to "PURE_MITHRIL", "heated" to "HOT_STUFF",
            "ambered" to "AMBER_MATERIAL", "fruitful" to "ONYX", "magnetic" to "LAPIS_CRYSTAL", "blessed" to "BLESSED_FRUIT", "bountiful" to "GOLDEN_BALL", "toil" to "TOIL_LOG",
            "moil" to "MOIL_LOG", "bulky" to "BULKY_STONE", "cubic" to "MOLTEN_CUBE", "undead" to "PREMIUM_FLESH", "perfect" to "DIAMOND_ATOM", "reinforced" to "RARE_DIAMOND",
            "ridiculous" to "RED_NOSE", "candied" to "CANDY_CORN", "empowered" to "SADAN_BROOCH", "precise" to "OPTICAL_LENS", "spiritual" to "SPIRIT_DECOY", "refined" to "REFINED_AMBER",
            "stellar" to "PETRIFIED_STARFALL", "dirty" to "DIRT_BOTTLE", "coldfused" to "ENTROPY_SUPPRESSOR"
        );
        private val COLORS: Map<Rarity, String> = mapOf(Rarity.COMMON to "§f", Rarity.UNCOMMON to "§a", Rarity.RARE to "§9", Rarity.EPIC to "§5", Rarity.LEGENDARY to "§6", Rarity.MYTHIC to "§d", Rarity.SPECIAL to "§c", Rarity.VERY_SPECIAL to "§c");
    }

    fun Item(Item: SkyBlockItem): WorthItem {
        val PetInfo: String = Item.Extra.getStringOr("petInfo", "");
        val Look: () -> ItemStack = {
            ItemLook.Stored(Item.Entry, Prices.Data(Item.ID));
        };
        if (Item.ID == PET && PetInfo.isNotEmpty()) return Pet(JsonParser.parseString(PetInfo).asJsonObject, Item.Lore, Look);
        if (Item.ID == BOOK) return WorthItem(BookName(Item), Item.Count, Item.Lore, Enchants(Item, 1.0), Look);
        val Parts: List<WorthPart> = Base(Item) + Upgrades(Item);
        if (Item.Entry.isEmpty) return Bare(Item.ID, Parts);
        return WorthItem(Item.Name, Item.Count, Item.Lore, Parts, Look);
    }

    private fun Bare(ID: String, Parts: List<WorthPart>): WorthItem {
        val Shown: WorthItem = Plain(Prices.Name(ID), ID, 1);
        return WorthItem(Shown.Name, 1, Shown.Lore, Parts) {
            ItemLook.Listed(ID, Prices.Data(ID));
        };
    }

    fun Plain(Name: String, ID: String, Count: Int): WorthItem {
        val Data: JsonObject? = Prices.Data(ID);
        val Tier: Rarity = Rarity.Of(Data?.let {
            Found: JsonObject -> JsonUtil.Text(Found, "tier");
        });
        return WorthItem(COLORS[Tier] + Name, Count, listOf("", COLORS[Tier] + "§l" + Tier.Title()), listOf(WorthPart(Name, Prices.Of(ID)))) {
            ItemLook.Listed(ID, Data);
        };
    }

    fun Pet(Data: JsonObject, Lore: List<String>? = null, Look: (() -> ItemStack)? = null): WorthItem {
        val Type: String = JsonUtil.Text(Data, "type") ?: "UNKNOWN";
        val Tier: Rarity = Rarity.Of(JsonUtil.Text(Data, "tier"));
        val Experience: Double = JsonUtil.Number(Data, "exp") ?: 0.0;
        val Held: String = JsonUtil.Text(Data, "heldItem") ?: "";
        val Skin: String = "PET_SKIN_" + JsonUtil.Text(Data, "skin");
        val Level: Int = Leveling.Pet(Type, Tier, Experience, Held).Level;
        val Parts: List<WorthPart> = listOf(WorthPart("Level " + Level + " Pet", PetBase(Type, Tier, Experience)), Part(Held), WorthPart(SkinName(Skin), Prices.Of(Skin)));
        val HeldLine: List<String> = if (Held.isEmpty()) listOf() else listOf("", "§6Held Item: §f" + Prices.Name(Held));
        val Details: List<String> = listOf("", "§7Experience: §e" + NumberUtil.Short(Experience)) + HeldLine + listOf("", COLORS[Tier] + "§l" + Tier.Title() + " PET");
        return WorthItem("§7[Lvl " + Level + "] " + COLORS[Tier] + JsonUtil.Pretty(Type), 1, Lore ?: Details, Parts, Look ?: {
            ItemLook.Pet(Type, Prices.Data(Skin));
        });
    }

    private fun Part(ID: String, Amount: Double = 1.0): WorthPart {
        return WorthPart(Prices.Name(ID), Prices.Of(ID) * Amount);
    }

    private fun SkinName(ID: String): String {
        val Name: String = Prices.Name(ID).replace(JOINED, " ");
        return if (Name.endsWith(SKIN)) Name else Name + " " + SKIN;
    }

    private fun PetBase(Type: String, Tier: Rarity, Experience: Double): Double {
        val Goals: List<Double> = Leveling.PetTotals(Type, Tier);
        val Suffix: String = "_" + Tier.name + "_" + Type;
        val Lowest: Double = Prices.Of("LVL_1" + Suffix);
        val Middle: Double = maxOf(Prices.Of("LVL_" + PET_LEVEL + Suffix), Lowest);
        val MiddleGoal: Double = Goals[PET_LEVEL - 1];
        if (Experience < MiddleGoal) return Between(Lowest, Middle, Experience / MiddleGoal);
        if (Goals.size < DRAGON_LEVEL) return Middle;
        val Highest: Double = maxOf(Prices.Of("LVL_" + DRAGON_LEVEL + Suffix), Middle);
        return Between(Middle, Highest, (Experience - MiddleGoal) / (Goals[DRAGON_LEVEL - 1] - MiddleGoal));
    }

    private fun Between(From: Double, To: Double, Share: Double): Double {
        return From + (To - From) * Share.coerceIn(0.0, 1.0);
    }

    private fun BookName(Item: SkyBlockItem): String {
        val Enchants: CompoundTag = Item.Extra.getCompoundOrEmpty("enchantments");
        val Only: String = Enchants.keySet().singleOrNull() ?: return Item.Name;
        return "§9" + EnchantName(Only, Enchants.getIntOr(Only, 1));
    }

    private fun Base(Item: SkyBlockItem): List<WorthPart> {
        if (Item.ID in RUNES) return Runes(Item.Extra, 1.0);
        if (Item.ID == CAKE) return listOf(WorthPart(BASE, Prices.Of(CAKE + "_" + Item.Extra.getIntOr("new_years_cake", 0))));
        val Skin: String = Item.Extra.getStringOr("skin", "");
        val Shiny: String = if (Item.Extra.getIntOr("is_shiny", 0) > 0) "_SHINY" else "";
        val Skinned: String = Item.ID + "_SKINNED_" + Skin;
        val Combined: String? = listOf(Skinned + Shiny, Skinned).firstOrNull(Prices::Has);
        if (Skin.isNotEmpty() && Combined != null) return listOf(WorthPart(BASE + " With " + SkinName(Skin), Prices.Of(Combined)));
        val Names: List<String> = listOf(Item.ID + Shiny, Item.ID, Item.ID.removePrefix(STARRED));
        val Base: WorthPart = WorthPart(BASE, Prices.Of(Names.firstOrNull(Prices::Has) ?: ""));
        return listOf(Base, WorthPart(SkinName(Skin), Prices.Of(Skin)));
    }

    private fun Upgrades(Item: SkyBlockItem): List<WorthPart> {
        val Extra: CompoundTag = Item.Extra;
        val Counted: List<WorthPart> = COUNTED.map {
            Kind: Upgrade ->
            val Count: Int = Extra.getIntOr(Kind.Attribute, 0);
            WorthPart(Times(Prices.Name(Kind.ID), Count), Prices.Of(Kind.ID) * Kind.Share * Count);
        };
        val Named: List<WorthPart> = NAMED.map {
            Kind: Upgrade -> Part(Kind.ID + Extra.getStringOr(Kind.Attribute, "").uppercase(), Kind.Share);
        };
        val Scrolls: List<WorthPart> = Extra.getListOrEmpty("ability_scroll").map {
            Scroll: Tag -> Part(Scroll.asString().orElse(""));
        };
        val Reforge: WorthPart = Part(REFORGES[Extra.getStringOr("modifier", "")] ?: "");
        val AppliedRunes: List<WorthPart> = if (Item.ID in RUNES) listOf() else Runes(Extra, RUNE_SHARE);
        return Counted + Named + Scrolls + Reforge + AppliedRunes + Potatoes(Extra) + Enchants(Item, ENCHANT_SHARE) + Stars(Item) + Gems(Extra.getCompoundOrEmpty("gems"));
    }

    private fun Times(Name: String, Count: Int): String {
        return if (Count > 1) Name + " x" + Count else Name;
    }

    private fun Potatoes(Extra: CompoundTag): List<WorthPart> {
        val Count: Int = Extra.getIntOr("hot_potato_count", 0);
        val Hot: Int = minOf(Count, POTATO_LIMIT);
        val Fuming: Int = maxOf(0, Count - POTATO_LIMIT);
        return listOf(WorthPart(Times("Hot Potato Book", Hot), Prices.Of("HOT_POTATO_BOOK") * Hot), WorthPart(Times("Fuming Potato Book", Fuming), Prices.Of("FUMING_POTATO_BOOK") * Fuming * FUMING_SHARE));
    }

    private fun Enchants(Item: SkyBlockItem, Share: Double): List<WorthPart> {
        val Enchants: CompoundTag = Item.Extra.getCompoundOrEmpty("enchantments");
        return Enchants.keySet().map {
            Name: String ->
            val Level: Int = Enchants.getIntOr(Name, 0);
            WorthPart(EnchantName(Name, Level), if (Name == EFFICIENCY) Efficiency(Item.ID, Level, Share) else Enchant(Name, Level) * Share);
        };
    }

    private fun Efficiency(ID: String, Level: Int, Share: Double): Double {
        val Included: Int = Prices.Data(ID)?.let {
            Found: JsonObject -> JsonUtil.Whole(Found, "enchantments", EFFICIENCY);
        } ?: 0;
        if (ID in SELF_LEVELING || Level <= Included) return 0.0;
        if (Level <= BOOK_EFFICIENCY) return Enchant(EFFICIENCY, Level) * Share;
        return Prices.Of("SIL_EX") * (Level - maxOf(BOOK_EFFICIENCY, Included)) * SILEX_SHARE;
    }

    private fun Enchant(Name: String, Level: Int): Double {
        return Prices.Of("ENCHANTMENT_" + Name.uppercase() + "_" + (if (Name in GROWING) 1 else Level));
    }

    private fun EnchantName(Name: String, Level: Int): String {
        return JsonUtil.Pretty(Name.removePrefix("ultimate_")) + " " + Level;
    }

    private fun Stars(Item: SkyBlockItem): List<WorthPart> {
        val Count: Int = maxOf(Item.Extra.getIntOr("upgrade_level", 0), Item.Extra.getIntOr("dungeon_item_level", 0));
        val Costs: List<Double> = Prices.StarCosts(Item.ID);
        val Masters: Int = if (Costs.size <= MASTER_STARS.size) maxOf(0, Count - MASTER_STARS.size) else 0;
        val Plain: WorthPart = WorthPart(Times("Stars", minOf(Count, Costs.size)), Costs.take(Count).sum() * STAR_SHARE);
        return MASTER_STARS.take(Masters).map {
            Star: String -> Part(Star);
        } + Plain;
    }

    private fun Gems(Slots: CompoundTag): List<WorthPart> {
        return Slots.keySet().mapNotNull {
            Slot: String ->
            val Type: String = GEM_SLOT.matchEntire(Slot)?.groupValues?.get(1) ?: return@mapNotNull null;
            val Quality: String = Slots.getString(Slot).orElseGet {
                Slots.getCompoundOrEmpty(Slot).getStringOr("quality", "");
            };
            Part(Quality + "_" + Slots.getStringOr(Slot + "_gem", Type) + "_GEM");
        };
    }

    private fun Runes(Extra: CompoundTag, Share: Double): List<WorthPart> {
        val Found: CompoundTag = Extra.getCompoundOrEmpty("runes");
        return Found.keySet().map {
            Name: String ->
            val Level: Int = Found.getIntOr(Name, 1);
            WorthPart(JsonUtil.Pretty(Name) + " Rune " + Level, Prices.Of("RUNE_" + Name.uppercase() + "_" + Level) * Share);
        };
    }
}
