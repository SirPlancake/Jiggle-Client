package dev.sirplancake.client.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sirplancake.client.util.JsonUtil;

class Market(Bazaar: JsonObject, private val Table: PriceTable) {
    companion object {
        private const val FRESH_MILLIS: Long = 300_000L;
        private const val RETRY_MILLIS: Long = 30_000L;
        private const val STARRED: String = "STARRED_";
        private const val ULTIMATE: String = "ULTIMATE_";
        private val SUFFIXES: Map<String, String> = mapOf("ESSENCE_" to " Essence", "SHARD_" to " Shard");
        private val FULL_NAMES: Set<String> = setOf("ULTIMATE_WISE", "ULTIMATE_JERRY");
        private val LEVELS: List<String> = listOf("", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X");
        private val BOOK: Regex = Regex("ENCHANTMENT_(.+)_(\\d+)");
        private val CODES: Regex = Regex("§.");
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

    private class Quote(val Offer: Double, val Order: Double);

    private val Quotes: Map<String, Quote> = (JsonUtil.Branch(Bazaar, "products") ?: JsonObject()).entrySet().associate {
        Entry: Map.Entry<String, JsonElement> -> Entry.key to Quote(Status(Entry.value, "buyPrice"), Status(Entry.value, "sellPrice"));
    };
    private val IDs: MutableMap<String, String> = HashMap();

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
        val Book: MatchResult? = BOOK.matchEntire(ID);
        if (Book != null) return BookName(Book.groupValues[1]) + " " + (LEVELS.getOrNull(Book.groupValues[2].toInt()) ?: Book.groupValues[2]);
        for ((Prefix: String, Suffix: String) in SUFFIXES) if (ID.startsWith(Prefix)) return JsonUtil.Pretty(ID.removePrefix(Prefix)) + Suffix;
        return Table.Name(ID).replace(CODES, "");
    }

    private fun BookName(Word: String): String {
        return JsonUtil.Pretty(if (Word in FULL_NAMES) Word else Word.removePrefix(ULTIMATE));
    }

    private fun Status(Product: JsonElement, Field: String): Double {
        return JsonUtil.Number(Product.asJsonObject, "quick_status", Field) ?: 0.0;
    }
}