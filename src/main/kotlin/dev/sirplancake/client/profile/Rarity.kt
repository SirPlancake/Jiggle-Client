package dev.sirplancake.client.profile;

enum class Rarity(val PetOffset: Int, val Color: Int) {
    COMMON(0, 0xFFFFFFFF.toInt()),
    UNCOMMON(6, 0xFF55FF55.toInt()),
    RARE(11, 0xFF5555FF.toInt()),
    EPIC(16, 0xFFAA00AA.toInt()),
    LEGENDARY(20, 0xFFFFAA00.toInt()),
    MYTHIC(20, 0xFFFF55FF.toInt()),
    SPECIAL(20, 0xFFFF5555.toInt()),
    VERY_SPECIAL(20, 0xFFFF5555.toInt());

    companion object {
        fun Of(Name: String?): Rarity {
            return entries.firstOrNull {
                Option: Rarity -> Option.name == Name;
            } ?: COMMON;
        }
    }

    fun Title(): String {
        return name.replace('_', ' ');
    }
}
