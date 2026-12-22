package dev.sirplancake.client.util.hypixel.map;

object RouteFinder {
    private const val ROOM_COST: Int = 1;
    private const val KEY_DOOR_COST: Int = 2;
    private const val DOOR_COST: Int = 50;

    private class Step(val Cell: Int, val Cost: Int, val Keys: Int);

    fun Find(Rooms: List<Room>, Doors: List<Door>): List<Int> {
        val Start: Int = FirstCell(Rooms, RoomType.ENTRANCE) ?: return listOf();
        val End: Int? = FirstCell(Rooms, RoomType.BLOOD);
        val Links: Map<Int, List<Step>> = Links(Rooms, Doors);
        val Costs: MutableMap<Int, Int> = mutableMapOf(Start to 0);
        val Keys: MutableMap<Int, Int> = mutableMapOf(Start to 0);
        val Previous: MutableMap<Int, Int> = mutableMapOf();
        val Open: MutableSet<Int> = mutableSetOf(Start);
        while (Open.isNotEmpty()) {
            val Cell: Int = Open.minBy {
                Candidate: Int -> Costs.getValue(Candidate);
            };
            if (Cell == End) return Trace(Previous, Cell);
            Open.remove(Cell);
            for (Next: Step in Links[Cell] ?: listOf()) {
                val Cost: Int = Costs.getValue(Cell) + Next.Cost;
                if (Cost >= (Costs[Next.Cell] ?: Int.MAX_VALUE)) continue;
                Costs[Next.Cell] = Cost;
                Keys[Next.Cell] = Keys.getValue(Cell) + Next.Keys;
                Previous[Next.Cell] = Cell;
                Open.add(Next.Cell);
            }
        }
        return UntilLastKeyDoor(Keys, Costs, Previous);
    }

    private fun UntilLastKeyDoor(Keys: Map<Int, Int>, Costs: Map<Int, Int>, Previous: Map<Int, Int>): List<Int> {
        val Most: Int = Keys.values.max();
        if (Most == 0) return listOf();
        val Last: Int = Keys.filterValues {
            Count: Int -> Count == Most;
        }.keys.minBy {
            Cell: Int -> Costs.getValue(Cell);
        };
        return Trace(Previous, Last);
    }

    private fun FirstCell(Rooms: List<Room>, Type: RoomType): Int? {
        return Rooms.firstOrNull {
            Target: Room -> Target.Type == Type;
        }?.Cells?.first();
    }

    private fun Links(Rooms: List<Room>, Doors: List<Door>): Map<Int, List<Step>> {
        val Owners: Map<Int, Room> = Rooms.flatMap {
            Target: Room -> Target.Cells.map {
                Cell: Int -> Cell to Target;
            };
        }.toMap();
        val Links: MutableMap<Int, MutableList<Step>> = mutableMapOf();
        for (Target: Door in Doors) {
            val First: Room? = Owners[Target.First];
            val Same: Boolean = First != null && First === Owners[Target.Second];
            val Keys: Int = if (!Same && Target.IsKey()) 1 else 0;
            val Cost: Int = if (Same) ROOM_COST else DoorCost(Target) ?: continue;
            Links.getOrPut(Target.First, ::mutableListOf).add(Step(Target.Second, Cost, Keys));
            Links.getOrPut(Target.Second, ::mutableListOf).add(Step(Target.First, Cost, Keys));
        }
        return Links;
    }

    private fun DoorCost(Target: Door): Int? {
        return when (Target.Type) {
            null -> null;
            DoorType.NORMAL -> DOOR_COST;
            else -> KEY_DOOR_COST;
        };
    }

    private fun Trace(Previous: Map<Int, Int>, End: Int): List<Int> {
        return generateSequence(End) {
            Cell: Int -> Previous[Cell];
        }.toList().reversed();
    }
}
