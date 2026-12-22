package dev.sirplancake.client.util.hypixel.map;

object MapSample {
    private const val LAYOUT: String = "ABBCDDEEFCDDGHFCIJGKKKKJGLMNNOPLLQRO";
    private val INFOS: Map<Char, RoomInfo> = mapOf(
        'A' to RoomInfo("Entrance", RoomType.ENTRANCE, 0),
        'B' to RoomInfo("Archway", RoomType.NORMAL, 3),
        'C' to RoomInfo("Gravel", RoomType.NORMAL, 6),
        'D' to RoomInfo("Mines", RoomType.NORMAL, 8),
        'E' to RoomInfo("Gold", RoomType.NORMAL, 1),
        'F' to RoomInfo("Pedestal", RoomType.NORMAL, 5),
        'G' to RoomInfo("Deathmite", RoomType.NORMAL, 6),
        'H' to RoomInfo("Fairy", RoomType.FAIRY, 0),
        'I' to RoomInfo("New Trap", RoomType.TRAP, 2),
        'J' to RoomInfo("Skull", RoomType.NORMAL, 4),
        'K' to RoomInfo("Hallway", RoomType.NORMAL, 4),
        'L' to RoomInfo("Spider", RoomType.NORMAL, 9),
        'M' to RoomInfo("Dragon", RoomType.CHAMPION, 0),
        'N' to RoomInfo("Crypt", RoomType.NORMAL, 4),
        'O' to RoomInfo("Balcony", RoomType.NORMAL, 4),
        'P' to RoomInfo("Quiz", RoomType.PUZZLE, 0),
        'Q' to RoomInfo("Blaze", RoomType.PUZZLE, 0),
        'R' to RoomInfo("Blood", RoomType.BLOOD, 0)
    );
    private val STATES: Map<Char, RoomState> = mapOf(
        'A' to RoomState.DISCOVERED, 'B' to RoomState.CLEARED, 'E' to RoomState.COMPLETE, 'F' to RoomState.COMPLETE,
        'G' to RoomState.CLEARED, 'H' to RoomState.COMPLETE, 'K' to RoomState.DISCOVERED, 'P' to RoomState.FAILED
    );
    private val KEY_DOORS: Map<Pair<Int, Int>, DoorType> = mapOf(
        Pair(0, 6) to DoorType.ENTRANCE, Pair(7, 13) to DoorType.WITHER, Pair(13, 19) to DoorType.WITHER,
        Pair(22, 28) to DoorType.WITHER, Pair(28, 34) to DoorType.BLOOD
    );
    private val OPENED: Set<Pair<Int, Int>> = setOf(Pair(7, 13), Pair(13, 19));
    private val DOORS: List<Pair<Int, Int>> = listOf(
        Pair(1, 7), Pair(2, 8), Pair(8, 9), Pair(3, 4), Pair(10, 16), Pair(16, 17), Pair(22, 23),
        Pair(6, 12), Pair(24, 30), Pair(24, 25), Pair(32, 33), Pair(20, 26), Pair(28, 29)
    );

    val PICTURE: MapPicture by lazy(::Build);

    private fun Build(): MapPicture {
        val Rooms: List<Room> = LAYOUT.indices.groupBy {
            Cell: Int -> LAYOUT[Cell];
        }.map {
            (Letter: Char, Cells: List<Int>) -> Room(Cells, INFOS.getValue(Letter), INFOS.getValue(Letter).Type, STATES[Letter] ?: RoomState.UNDISCOVERED);
        };
        val Inner: List<Pair<Int, Int>> = DungeonMap.Grid().filter {
            Target: Door -> LAYOUT[Target.First] == LAYOUT[Target.Second];
        }.map {
            Target: Door -> Pair(Target.First, Target.Second);
        };
        val Doors: List<Door> = (Inner + DOORS + KEY_DOORS.keys).map {
            Ends: Pair<Int, Int> -> MakeDoor(Ends, Ends in Inner);
        };
        return MapPicture(Rooms, Doors, RouteFinder.Find(Rooms, Doors), DungeonMap.SIZE, DungeonMap.SIZE);
    }

    private fun MakeDoor(Ends: Pair<Int, Int>, Inner: Boolean): Door {
        val Made: Door = Door(Ends.first, Ends.second);
        if (!Inner) Made.Type = KEY_DOORS[Ends] ?: DoorType.NORMAL;
        Made.Opened = Ends in OPENED;
        return Made;
    }
}
