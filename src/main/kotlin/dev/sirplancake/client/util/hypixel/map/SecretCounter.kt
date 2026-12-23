package dev.sirplancake.client.util.hypixel.map;

import kotlin.math.abs;
import kotlin.math.roundToInt;

class SecretCounter {
    companion object {
        private const val SETTLE_MILLIS: Long = 4000L;
        private const val VISIT_MILLIS: Long = 5000L;
        private const val UNKNOWN: String = "";
        private const val MORE: String = "+";
        private const val NONE: String = "?";
    }

    private class Rise(val At: Long, var Amount: Int, val Rooms: Set<String>);

    private class Credit(val At: Long, var Amount: Int);

    private val Found: MutableMap<String, Int> = mutableMapOf();
    private val Unsure: MutableSet<String> = mutableSetOf();
    private val Finished: MutableSet<String> = mutableSetOf();
    private val Visits: MutableMap<String, Long> = mutableMapOf();
    private val Rises: ArrayDeque<Rise> = ArrayDeque();
    private val Credits: MutableList<Credit> = mutableListOf();
    private var LastHeard: String? = null;
    private var Total: Int? = null;

    fun Hear(Info: RoomInfo, Count: Int) {
        val Before: Int? = Found[Info.Name];
        if (LastHeard == Info.Name && Before != null && Count > Before) Credits.add(Credit(System.currentTimeMillis(), Count - Before));
        LastHeard = Info.Name;
        Found[Info.Name] = Count;
        Unsure.remove(Info.Name);
    }

    fun Shown(Target: Room, Info: RoomInfo): String {
        val Count: Int = CountOf(Target, Info);
        if (Target.State == RoomState.COMPLETE || Info.Name !in Unsure || Count >= Info.Secrets) return Count.toString();
        return if (Count == 0) NONE else Count.toString() + MORE;
    }

    fun Follow(Rooms: List<Room>, Markers: List<PaperMap.Marker>, Here: RoomInfo?, Listed: Int) {
        val Now: Long = System.currentTimeMillis();
        for (Spot: PaperMap.Marker in Markers) {
            val Cell: Int = Spot.Z.roundToInt() * DungeonMap.SIZE + Spot.X.roundToInt();
            val Inside: Room = Rooms.firstOrNull {
                Target: Room -> Cell in Target.Cells;
            } ?: continue;
            Visits[Inside.Info?.Name ?: UNKNOWN] = Now;
        }
        Finish(Rooms, Now);
        val Before: Int = Total ?: Listed;
        Total = maxOf(Before, Listed);
        if (Listed > Before) Rises.add(Rise(Now, Listed - Before, Visits.filter {
            (Name: String, At: Long) -> Now - At <= VISIT_MILLIS && Name != Here?.Name;
        }.keys));
        while (Rises.isNotEmpty() && Now - Rises.first().At >= SETTLE_MILLIS) Settle(Rises.removeFirst(), Rooms, Listed);
        Credits.removeIf {
            Known: Credit -> Known.Amount == 0 || Now - Known.At > 2 * SETTLE_MILLIS + VISIT_MILLIS;
        };
        if (Rises.isEmpty() && Counted(Rooms) >= Listed) Unsure.clear();
    }

    private fun Finish(Rooms: List<Room>, Now: Long) {
        for (Target: Room in Rooms) {
            val Info: RoomInfo = Target.Info ?: continue;
            if (Target.State != RoomState.COMPLETE || !Finished.add(Info.Name)) continue;
            val Missing: Int = Info.Secrets - (Found[Info.Name] ?: 0);
            if (Missing > 0) Credits.add(Credit(Now, if (Info.Name in Unsure) 1 else Missing));
        }
    }

    private fun Settle(Change: Rise, Rooms: List<Room>, Listed: Int) {
        for (Known: Credit in Credits) {
            if (abs(Known.At - Change.At) > VISIT_MILLIS) continue;
            val Used: Int = minOf(Known.Amount, Change.Amount);
            Known.Amount -= Used;
            Change.Amount -= Used;
        }
        val Amount: Int = minOf(Change.Amount, Listed - Counted(Rooms));
        if (Amount <= 0) return;
        val Open: Map<String, Int> = Rooms.mapNotNull {
            Target: Room -> Target.Info?.let {
                Info: RoomInfo -> Info.Name to Info.Secrets - CountOf(Target, Info);
            };
        }.filter {
            (Name: String, Left: Int) -> Name in Change.Rooms && Left > 0;
        }.toMap();
        val Only: String? = if (UNKNOWN in Change.Rooms) null else Open.keys.singleOrNull();
        if (Only == null) {
            Unsure.addAll(Open.keys);
            return;
        }
        Found[Only] = (Found[Only] ?: 0) + minOf(Amount, Open.getValue(Only));
    }

    private fun Counted(Rooms: List<Room>): Int {
        return Rooms.sumOf {
            Target: Room -> Target.Info?.let {
                Info: RoomInfo -> CountOf(Target, Info);
            } ?: 0;
        };
    }

    private fun CountOf(Target: Room, Info: RoomInfo): Int {
        return if (Target.State == RoomState.COMPLETE) Info.Secrets else Found[Info.Name] ?: 0;
    }
}