package dev.sirplancake.client.util.hypixel;

sealed interface MenuStep {
    class Press(val Name: String) : MenuStep;
    class Sign(val Text: String) : MenuStep;
    class Anvil(val Text: String) : MenuStep;
}

class MenuEdit(val Name: String, val Steps: List<MenuStep>, val Part: Int = 0, val Wanted: String? = null, val Leaves: Boolean = false);
