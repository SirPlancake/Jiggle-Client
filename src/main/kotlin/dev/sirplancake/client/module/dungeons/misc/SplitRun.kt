package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.util.hypixel.DungeonScore;

class SplitRun(val Floor: String, val StartedAt: Long) {
    class Part(val Name: String, private val EndLines: List<String> = listOf()) {
        fun Ends(Text: String): Boolean {
            return EndLines.any(Text::startsWith);
        }
    }

    companion object {
        const val START: String = "[NPC] Mort: Here, I found this map when I first entered the dungeon.";
        private const val BOSS: String = "[BOSS] ";
        private const val WATCHER: String = BOSS + "The Watcher: ";
        private const val ENTRANCE: String = "E";
        private const val LAST_FLOOR: Char = '7';
        private const val MASTER_SEVEN: String = "M7";
        private val DEFEATED: Regex = Regex("^☠ Defeated .+ in (?:\\d+h )?\\d+m \\d+s");
        private val OPEN: Part = Part("Blood Open", listOf("The BLOOD DOOR has been opened!", WATCHER));
        private val CLEAR: Part = Part("Blood Clear", listOf(WATCHER + "You have proven yourself. You may pass."));
        private val WITHERS: List<Part> = listOf(
            Part("Maxor", listOf(BOSS + "Storm:")),
            Part("Storm", listOf(BOSS + "Goldor:")),
            Part("Terminals", listOf("The Core entrance is opening!")),
            Part("Goldor", listOf(BOSS + "Necron:")),
            Part("Necron", listOf(BOSS + "Wither King:"))
        );

        fun PartsOf(Floor: String): List<Part> {
            if (Floor == ENTRANCE) return listOf(OPEN, CLEAR);
            val Start: List<Part> = listOf(OPEN, CLEAR, Part("Portal", listOf(BOSS + DungeonScore.BossOf(Floor) + ":")));
            if (Floor.last() != LAST_FLOOR) return Start + Part("Boss");
            return Start + WITHERS + if (Floor == MASTER_SEVEN) listOf(Part("Dragons")) else listOf();
        }
    }

    val Parts: List<Part> = PartsOf(Floor);
    val Times: Array<Long?> = arrayOfNulls(Parts.size);
    var Current: Int = 0
        private set;

    fun IsDone(): Boolean {
        return Current == Parts.size;
    }

    fun Hear(Text: String, Now: Long): Int? {
        if (IsDone()) return null;
        val Ended: Int = if (DEFEATED.containsMatchIn(Text)) Parts.lastIndex else (Current until Parts.lastIndex).firstOrNull {
            Index: Int -> Parts[Index].Ends(Text);
        } ?: return null;
        Times[Ended] = Now - StartedAt;
        Current = Ended + 1;
        return Ended;
    }

    fun Duration(Index: Int): Long? {
        val End: Long = Times[Index] ?: return null;
        return End - if (Index == 0) 0L else Times[Index - 1] ?: return null;
    }
}
