package dev.sirplancake.client.module.dungeons.misc;

class PartyMember(val Name: String, val Class: String, val Level: String);

class PartyListing(val Leader: String, val Floor: String?, val Note: String, val ClassLevel: String?, val DungeonLevel: String?, val Members: List<PartyMember>, val Status: String) {
    companion object {
        const val SIZE: Int = 5;
        private const val MEMBERS: String = "Members:";
        private const val NOTE: String = "Note:";
        private const val REQUIRED: String = "Level Required";
        private const val EMPTY: String = "Empty";
        private const val JOIN: String = "Click to join!";
        private const val MINE: String = "You are in this party!";
        private const val ENTRANCE: String = "Entrance";
        private val CLASSES: List<String> = listOf("Healer", "Mage", "Berserk", "Archer", "Tank");
        private val NUMERALS: List<String> = listOf("I", "II", "III", "IV", "V", "VI", "VII");
        private val LEADER: Regex = Regex("(.+)'s Party");
        private val MASTER: Regex = Regex("Dungeon: (?:Master|MM).*");
        private val FLOOR: Regex = Regex("Floor: (?:Floor )?(\\w+)");
        private val CLASS_LEVEL: Regex = Regex("Class Level Required: (\\d+)");
        private val DUNGEON_LEVEL: Regex = Regex("(?:Dungeon|Catacombs) Level Required: (\\d+)");
        private val MEMBER: Regex = Regex("(?:\\[[^]]+] )?(\\w{1,16}): (\\w+) \\((\\d+)\\)");

        fun Read(Name: String, Lore: List<String>): PartyListing? {
            val Leader: String = LEADER.matchEntire(Name)?.groupValues?.get(1) ?: return null;
            val Split: Int = Lore.indexOf(MEMBERS);
            if (Split < 0) return null;
            val Details: List<String> = Lore.take(Split);
            val Rest: List<String> = Lore.drop(Split + 1).filter {
                Line: String -> Line.isNotEmpty() && Line != EMPTY && Line != JOIN;
            };
            val Members: List<PartyMember> = Rest.mapNotNull(MEMBER::matchEntire).map {
                Match: MatchResult -> PartyMember(Match.groupValues[1], Match.groupValues[2], Match.groupValues[3]);
            };
            val Status: String = Rest.filterNot(MEMBER::matches).joinToString(" ");
            return PartyListing(Leader, FloorOf(Details), NoteOf(Details), Find(Details, CLASS_LEVEL), Find(Details, DUNGEON_LEVEL), Members, Status);
        }

        private fun FloorOf(Details: List<String>): String? {
            val Floor: String = Find(Details, FLOOR) ?: return null;
            if (Floor == ENTRANCE) return "E";
            val Number: Int = Floor.toIntOrNull() ?: (NUMERALS.indexOf(Floor) + 1);
            if (Number !in 1..NUMERALS.size) return null;
            return (if (Details.any(MASTER::matches)) "M" else "F") + Number;
        }

        private fun NoteOf(Details: List<String>): String {
            return Details.dropWhile {
                Line: String -> !Line.startsWith(NOTE);
            }.takeWhile {
                Line: String -> Line.isNotEmpty() && REQUIRED !in Line;
            }.joinToString(" ").removePrefix(NOTE).trim();
        }

        private fun Find(Details: List<String>, Pattern: Regex): String? {
            return Details.firstNotNullOfOrNull(Pattern::matchEntire)?.groupValues?.get(1);
        }
    }

    val Mine: Boolean = Status == MINE;

    fun Missing(): List<String> {
        if (Members.size >= SIZE) return listOf();
        return CLASSES - Members.map(PartyMember::Class).toSet();
    }
}
