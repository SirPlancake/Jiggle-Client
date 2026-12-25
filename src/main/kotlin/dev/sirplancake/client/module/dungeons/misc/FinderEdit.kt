package dev.sirplancake.client.module.dungeons.misc;

sealed interface FinderStep {
    class Press(val Name: String) : FinderStep;
    class Sign(val Text: String) : FinderStep;
    class Anvil(val Text: String) : FinderStep;
}

class FinderEdit(val Name: String, val Steps: List<FinderStep>, val Part: Int = 0, val Wanted: String? = null, val Leaves: Boolean = false);
