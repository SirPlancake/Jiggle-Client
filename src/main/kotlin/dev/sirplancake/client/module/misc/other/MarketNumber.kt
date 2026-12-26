package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.util.hypixel.Terminals;

class MarketNumber(val Text: String, val Target: MarketPress?, val Current: Boolean = false) {
    companion object {
        private const val SKIPPED: String = "...";
        private val PAGE: Regex = Regex("\\(([\\d,]+)/([\\d,]+)\\)");
        private val SKIPS: Regex = Regex("(?i)right[- ]click.*(?:skip|first|last).*");

        fun Of(Previous: MarketItem?, Next: MarketItem?): List<MarketNumber> {
            val Page: MatchResult = listOfNotNull(Previous, Next).flatMap(MarketItem::Lore).firstNotNullOfOrNull(PAGE::matchEntire) ?: return listOf();
            val Now: Int = NumberOf(Page.groupValues[1]) ?: return listOf();
            val Last: Int = NumberOf(Page.groupValues[2]) ?: return listOf();
            val Numbers: MutableList<MarketNumber> = mutableListOf();
            if (Now > 2 && Skips(Previous)) Numbers += Link(1, Previous, Terminals.RIGHT_BUTTON);
            if (Now > 3 && Skips(Previous)) Numbers += MarketNumber(SKIPPED, null);
            if (Now > 1) Numbers += Link(Now - 1, Previous, Terminals.LEFT_BUTTON);
            Numbers += MarketNumber("%,d".format(Now), null, true);
            if (Now < Last) Numbers += Link(Now + 1, Next, Terminals.LEFT_BUTTON);
            if (Now < Last - 2 && Skips(Next)) Numbers += MarketNumber(SKIPPED, null);
            if (Now < Last - 1 && Skips(Next)) Numbers += Link(Last, Next, Terminals.RIGHT_BUTTON);
            return Numbers;
        }

        private fun NumberOf(Text: String): Int? {
            return Text.replace(",", "").toIntOrNull();
        }

        private fun Skips(Arrow: MarketItem?): Boolean {
            return Arrow?.Lore?.any(SKIPS::matches) == true;
        }

        private fun Link(Page: Int, Arrow: MarketItem?, Button: Int): List<MarketNumber> {
            return listOfNotNull(Arrow?.let {
                Item: MarketItem -> MarketNumber("%,d".format(Page), MarketPress(Item, Button));
            });
        }
    }
}
