package dev.sirplancake.client.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.JsonUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.io.InputStream;
import java.io.Reader;

class Market(Bazaar: JsonObject, private val Table: PriceTable) {
    companion object {
        private const val FRESH_MILLIS: Long = 300_000L;
        private const val RETRY_MILLIS: Long = 30_000L;
        private const val STARRED: String = "STARRED_";
        private const val ULTIMATE: String = "ULTIMATE_";
        private const val SHARD: String = "SHARD_";
        private const val PET: String = "PET_";
        private const val NORMAL_STARS: Int = 5;
        private const val ALL_STARS: Int = 10;
        private val SUFFIXES: Map<String, String> = mapOf("ESSENCE_" to " Essence", SHARD to " Shard", "FACTION_RABBIT_" to "");
        private val FULL_NAMES: Set<String> = setOf("ULTIMATE_WISE", "ULTIMATE_JERRY");
        private val LEVELS: List<String> = listOf("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X");
        private val BOOK: Regex = Regex("ENCHANTMENT_(.+)_(\\d+)");
        private val PETS: Regex = Regex("LVL_100_[A-Z]+_((?!.*_SKINNED_).+)");
        private val CODES: Regex = Regex("§.");
        private val RENAMED: Map<String, String> by lazy {
            val File: InputStream = Market::class.java.getResourceAsStream("/assets/" + JiggleClient.MOD_ID + "/market_names.json") ?: return@lazy mapOf();
            File.reader().use {
                Reader: Reader -> JsonParser.parseReader(Reader).asJsonObject.entrySet().associate {
                    Entry: Map.Entry<String, JsonElement> -> Entry.key to Entry.value.asString;
                };
            };
        };
        private var Loaded: Market? = null;
        private var NextAt: Long = 0L;
        var Problem: String? = null
            private set;

        fun Latest(): Market? {
            if (System.currentTimeMillis() < NextAt) return Loaded;
            NextAt = Long.MAX_VALUE;
            HypixelAPI.LoadMarket({
                Fresh: Market ->
                Loaded = Fresh;
                Problem = null;
                NextAt = System.currentTimeMillis() + FRESH_MILLIS;
            }, {
                Reason: String ->
                Problem = Reason;
                NextAt = System.currentTimeMillis() + RETRY_MILLIS;
            });
            return Loaded;
        }
    }

    private class Quote(val Offer: Double, val Order: Double, val Stock: Double, val Traded: Double);

    private val Quotes: Map<String, Quote> = (JsonUtil.Branch(Bazaar, "products") ?: JsonObject()).entrySet().associate {
        Entry: Map.Entry<String, JsonElement> -> Entry.key to Quote(Status(Entry.value, "buyPrice"), Status(Entry.value, "sellPrice"), Status(Entry.value, "sellVolume"), Status(Entry.value, "buyMovingWeek"));
    };
    private val IDs: MutableMap<String, String> = HashMap();
    val Products: List<Good> = Quotes.filterValues {
        Known: Quote -> Known.Stock > 0.0;
    }.map {
        Entry: Map.Entry<String, Quote> -> Good(Name(Entry.key), Entry.value.Traded, 0, 0) {
            Look(Entry.key);
        };
    };
    val Auctions: List<Good> = AuctionItems() + Pets();

    init {
        for (ID: String in Table.Named()) if (!ID.startsWith(STARRED)) IDs[Name(ID).lowercase()] = ID;
        for (ID: String in Quotes.keys) IDs[Name(ID).lowercase()] = ID;
    }

    fun Find(Name: String): String? {
        return IDs[Name.lowercase()];
    }

    fun Price(ID: String, Instantly: Boolean): Double? {
        val Known: Quote = Quotes[ID] ?: return if (Table.Has(ID)) Table.Of(ID) else null;
        return if (Instantly || Known.Offer == 0.0) Known.Order else Known.Offer;
    }

    fun Name(ID: String): String {
        RENAMED[ID]?.let {
            Known: String -> return Known;
        };
        val Book: MatchResult? = BOOK.matchEntire(ID);
        if (Book != null) return BookName(Book.groupValues[1]) + " " + (LEVELS.getOrNull(Book.groupValues[2].toInt()) ?: Book.groupValues[2]);
        for ((Prefix: String, Suffix: String) in SUFFIXES) if (ID.startsWith(Prefix)) return JsonUtil.Pretty(ID.removePrefix(Prefix)) + Suffix;
        return Table.Name(ID).replace(CODES, "");
    }

    private fun BookName(Word: String): String {
        val Short: String = if (Word in FULL_NAMES) Word else Word.removePrefix(ULTIMATE);
        return RENAMED[Short] ?: JsonUtil.Pretty(Short);
    }

    private fun AuctionItems(): List<Good> {
        return Table.Named().filter {
            ID: String -> Table.Has(ID) && ID !in Quotes && !ID.startsWith(STARRED);
        }.map {
            ID: String -> Good(Name(ID), 0.0, 0, StarLimit(ID)) {
                Look(ID);
            };
        }.distinctBy(Good::Name);
    }

    private fun StarLimit(ID: String): Int {
        val Costs: Int = Table.StarCosts(ID).size;
        if (Costs == 0) return 0;
        return if (Costs > NORMAL_STARS) NORMAL_STARS else ALL_STARS;
    }

    private fun Pets(): List<Good> {
        return Table.Priced().mapNotNull {
            ID: String -> PETS.matchEntire(ID)?.groupValues?.get(1);
        }.distinct().map {
            Type: String -> Good(RENAMED[PET + Type] ?: JsonUtil.Pretty(Type), 0.0, Leveling.PetTotals(Type, Rarity.LEGENDARY).size, 0) {
                ItemLook.Pet(Type, null);
            };
        };
    }

    private fun Look(ID: String): ItemStack {
        if (BOOK.matches(ID)) return ItemStack(Items.ENCHANTED_BOOK);
        if (ID.startsWith(SHARD)) return ItemStack(Items.PRISMARINE_SHARD);
        return ItemLook.Listed(ID, Table.Data(ID));
    }

    private fun Status(Product: JsonElement, Field: String): Double {
        return JsonUtil.Number(Product.asJsonObject, "quick_status", Field) ?: 0.0;
    }
}