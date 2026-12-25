package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.util.RainbowUtil;

object MaxEnchants {
    private const val BOLD: String = "§l";
    private val CODES: Regex = Regex("§.");
    private val ENCHANT: Regex = Regex("([A-Za-z][A-Za-z '-]+) ([IVX]+)");
    private val NUMERALS: List<String> = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X");
    private val LEVELS: Map<String, Int> = mapOf(
        1 to "Aqua Affinity, Great Spook, One For All, Piercing, Replenish, Silk Touch, Smelting Touch, Telekinesis, True Protection",
        2 to "Flame, Frost Walker, Knockback, Punch",
        3 to "Depth Strider, Divine Gift, Fire Aspect, Flowstate, Mana Steal, Rainbow, Sugar Rush, Tabasco, Tidal",
        4 to "Dedication, Fortune, Respiration, Snipe, Thorns",
        5 to "Bank, Big Brain, Bobbin' Time, Bug Blender, Cayenne, Chance, Chimera, Combo, Corruption, Counter-Strike, Crop Fever, Delicate, Dragon Tracer, Drain, Duplex, Experience, Fatal Tempo, Feast, First Impression, First Strike, Flash, Green Thumb, Habanero Tactics, Ice Cold, Impaling, Inferno, Lapidary, Last Stand, Legion, Life Steal, Missile, No Pain No Gain, Overload, Paleontologist, Petalfall, Prismatic, Prosperity, Quantum, Quick Bite, Reflection, Refrigerate, Rejuvenate, Rend, Respite, Small Brain, Smarty Pants, Soul Eater, Sunset, Swarm, The One, Transylvanian, Triple-Strike, Ultimate Jerry, Ultimate Wise, Vicious, Wisdom",
        6 to "Angler, Blessing, Caster, Charm, Cleave, Cubism, Execute, Forest Pledge, Gravity, Harvesting, Karma, Lethality, Lure, Magnet, Pesterminator, Prosecute, Pyroclasm, Scavenger, Scuba, Smoldering, Stealth, Vampirism, Woodsplitter",
        7 to "Bane of Arthropods, Blast Protection, Butcher, Critical, Ender Slayer, Fire Protection, Frail, Giant Killer, Growth, Looting, Luck, Luck of the Sea, Piscary, Power, Projectile Protection, Protection, Sharpness, Smite, Spiked Hook, Thunderbolt, Thunderlord, Titan Killer, Turbo-Cacti, Turbo-Cane, Turbo-Carrot, Turbo-Cocoa, Turbo-Melon, Turbo-Moonflower, Turbo-Mushrooms, Turbo-Potato, Turbo-Pumpkin, Turbo-Rose, Turbo-Sunflower, Turbo-Warts, Turbo-Wheat, Venomous",
        10 to "Absorb, Champion, Compact, Cultivating, Efficiency, Expertise, Feather Falling, Hardened Vitality, Hecatomb, Infinite Quiver, Strong Vitality, Toxophilite, Vampiric Vitality, Vivacious Vitality"
    ).flatMap {
        Entry: Map.Entry<Int, String> -> Entry.value.split(", ").map {
            Name: String -> Name to Entry.key;
        };
    }.toMap();

    fun Shine(Enchant: String): String {
        val Plain: String = Enchant.replace(CODES, "").trim();
        val (Name: String, Level: String) = ENCHANT.matchEntire(Plain)?.destructured ?: return Enchant;
        val Highest: Int = LEVELS[Name] ?: return Enchant;
        if (NUMERALS.indexOf(Level) + 1 < Highest) return Enchant;
        return RainbowUtil.CODE + (if (BOLD in Enchant) BOLD else "") + Plain;
    }
}