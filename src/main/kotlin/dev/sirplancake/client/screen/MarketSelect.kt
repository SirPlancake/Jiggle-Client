package dev.sirplancake.client.screen;

import dev.sirplancake.client.profile.Rarity;
import dev.sirplancake.client.screen.widget.SelectWidget;

class MarketSelect(val Options: List<String>, val Choice: String, OnPick: (String) -> Unit) {
    companion object {
        private val COLORS: Map<String, Int> = mapOf("Common" to Rarity.COMMON.Color, "Uncommon" to Rarity.UNCOMMON.Color, "Rare" to Rarity.RARE.Color, "Epic" to Rarity.EPIC.Color, "Legendary" to Rarity.LEGENDARY.Color, "Mythic" to Rarity.MYTHIC.Color, "Divine" to 0xFF55FFFF.toInt(), "Special" to Rarity.SPECIAL.Color, "Very Special" to Rarity.VERY_SPECIAL.Color, "Ultimate" to 0xFFAA0000.toInt());
    }

    val Color: Int? = COLORS[Choice];
    val Widget: SelectWidget = SelectWidget(Options, setOf(Choice), Upward = true, Colors = COLORS) {
        Picked: Set<String> -> OnPick(Picked.first());
    };
}
