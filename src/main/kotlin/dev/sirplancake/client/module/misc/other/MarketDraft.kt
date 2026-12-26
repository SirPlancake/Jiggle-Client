package dev.sirplancake.client.module.misc.other;

class MarketDraft(val IsBIN: Boolean, val Price: MarketItem, val Duration: MarketItem, val Submit: MarketItem, val Switch: MarketItem?, val Chosen: MarketItem?) {
    companion object {
        const val VALUE: String = ": ";
        private const val BIN: String = "BIN";
        private const val COINS: String = " coins";
        private const val LASTS: String = "Duration: ";
        private const val CREATE: String = "Create ";
        private const val SWITCH: String = "Switch to ";
        private const val EMPTY: String = "Click an item";
        private val PRICES: List<String> = listOf("Item price: ", "Starting bid: ");

        fun Of(Title: String, Contents: List<MarketItem>, Links: List<MarketItem>): MarketDraft? {
            val Price: MarketItem = Contents.firstOrNull {
                Item: MarketItem -> PRICES.any(Item.Name::startsWith);
            } ?: return null;
            val Duration: MarketItem = Starting(Contents, LASTS) ?: return null;
            val Submit: MarketItem = Starting(Contents, CREATE) ?: return null;
            return MarketDraft(BIN in Title, Price, Duration, Submit, Starting(Links + Contents, SWITCH), (Contents - setOf(Price, Duration, Submit)).firstOrNull {
                Item: MarketItem -> !Item.Name.startsWith(SWITCH);
            });
        }

        private fun Starting(Items: List<MarketItem>, Start: String): MarketItem? {
            return Items.firstOrNull {
                Item: MarketItem -> Item.Name.startsWith(Start);
            };
        }
    }

    val PriceName: String = Price.Name.substringBefore(VALUE);
    val PriceText: String = Price.Name.substringAfter(VALUE).removeSuffix(COINS);
    val Lasts: String = Duration.Name.substringAfter(VALUE);
    val HasItem: Boolean = Chosen != null && !Chosen.Name.startsWith(EMPTY);
}
