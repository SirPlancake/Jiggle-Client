package dev.sirplancake.client.module.misc.render;

enum class ItemGroup(private val Types: Set<String>) {
    WEAPON(setOf("SWORD", "LONGSWORD", "BOW", "SHORTBOW", "WAND", "WEAPON", "DAGGER")),
    ARMOR(setOf("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS", "MASK")),
    EQUIPMENT(setOf("NECKLACE", "CLOAK", "BELT", "GLOVES", "BRACELET")),
    TOOL(setOf("PICKAXE", "DRILL", "AXE", "HOE", "SHOVEL", "SHEARS", "GAUNTLET", "ROD", "VACUUM", "CAN", "CHISEL", "TOOL")),
    OTHER(setOf());

    companion object {
        private val CODES: Regex = Regex("§.");
        private val RARITY: Regex = Regex("(?:^|\\s)(?:COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC|DIVINE|SUPREME|SPECIAL|ULTIMATE|ADMIN)((?: [A-Z]{2,})*)(?:\\s|$)");

        fun Of(Lore: List<String>): ItemGroup {
            val Found: MatchResult = Lore.asReversed().firstNotNullOfOrNull {
                Line: String -> RARITY.find(Line.replace(CODES, "").trim());
            } ?: return OTHER;
            val Type: String = Found.groupValues[1].trim().substringAfterLast(' ');
            return entries.firstOrNull {
                Group: ItemGroup -> Type in Group.Types;
            } ?: OTHER;
        }
    }
}