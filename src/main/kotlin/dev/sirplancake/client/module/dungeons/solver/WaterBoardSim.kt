package dev.sirplancake.client.module.dungeons.solver;

class WaterBoardLayout(
    val Width: Int,
    val Walls: BooleanArray,
    val SlotCell: IntArray,
    val SlotLever: IntArray,
    val Source: Int,
    val Outlets: IntArray,
    val Sideways: IntArray,
    val Spread: IntArray,
    val Nudge: IntArray
);

class WaterBoardSim private constructor(
    val Layout: WaterBoardLayout,
    val Cells: IntArray,
    private val Due: IntArray,
    private val Queue: Array<IntArray>,
    private val QueueSize: IntArray,
    val SlotIn: BooleanArray,
    private val LandAt: IntArray
) {
    companion object {
        const val AIR: Int = -1;
        const val SOLID: Int = -2;
        const val FLOWING: Int = 16;
        const val NEVER: Int = Int.MIN_VALUE;
        const val WATER_LEVER: Int = 6;
        const val WATER_BIT: Int = 1 shl WATER_LEVER;
        const val SLOT_BITS: Int = WATER_BIT - 1;
        private const val LEVEL_BITS: Int = 15;
        private const val FALLING: Int = 8;
        private const val RATE: Int = 5;
        private const val LAND: Int = 2;
        private const val BUCKETS: Int = 8;
        private const val BUCKET_MASK: Int = BUCKETS - 1;
        private const val QUEUE_START: Int = 16;
        private const val REACH: Int = 4;
        private const val FAR: Int = 1000;
        private const val HASH_MULTIPLIER: Long = 0x100000001B3L;
        private const val HASH_START: Long = -0x340D631B7BDDDCDBL;

        fun Start(Layout: WaterBoardLayout, SlotIn: BooleanArray, Closed: Int): WaterBoardSim {
            val Cells: IntArray = IntArray(Layout.Walls.size) {
                Index: Int -> if (Layout.Walls[Index]) SOLID else AIR;
            };
            for (Slot: Int in Layout.SlotCell.indices) Cells[Layout.SlotCell[Slot]] = if (SlotIn[Slot]) SOLID else AIR;
            Cells[Layout.Source] = SOLID;
            val Sim: WaterBoardSim = WaterBoardSim(
                Layout, Cells, IntArray(Cells.size) { NEVER }, Array(BUCKETS) { IntArray(QUEUE_START) }, IntArray(BUCKETS),
                SlotIn.copyOf(), IntArray(SlotIn.size) { NEVER }
            );
            Sim.Closed = Closed;
            return Sim;
        }

        fun Observed(Layout: WaterBoardLayout, SlotIn: BooleanArray, Closed: Int, Water: IntArray, SourceOn: Boolean): WaterBoardSim {
            val Sim: WaterBoardSim = Start(Layout, SlotIn, Closed);
            for (Index: Int in Water.indices) {
                if (Water[Index] >= 0 && Sim.Cells[Index] == AIR) Sim.Cells[Index] = Water[Index];
            }
            if (SourceOn) {
                Sim.Cells[Layout.Source] = 0;
                Sim.SourceOn = true;
            }
            for (Outlet: Int in Layout.Outlets.indices) {
                if (Sim.Cells[Layout.Outlets[Outlet]] >= 0) Sim.Wet = Sim.Wet or (1 shl Outlet);
            }
            for (Index: Int in Sim.Cells.indices) {
                if (Sim.Cells[Index] >= 0) {
                    Sim.Cells[Index] = Sim.Cells[Index] or FLOWING;
                    Sim.Schedule(Index);
                }
            }
            return Sim;
        }
    }

    var Time: Int = 0
        private set;
    var SourceOn: Boolean = false
        private set;
    var Closed: Int = 0
        private set;
    var Wet: Int = 0
        private set;
    var WrongHits: Int = 0
        private set;
    var SolvedAt: Int = NEVER
        private set;
    private var Pending: Int = 0;
    private var Landing: Int = 0;
    private var Changed: Boolean = true;
    private var Adjacent: Int = 0;

    fun Copy(): WaterBoardSim {
        val Sim: WaterBoardSim = WaterBoardSim(
            Layout, Cells.copyOf(), Due.copyOf(), Array(BUCKETS) {
                Bucket: Int -> Queue[Bucket].copyOf(maxOf(QUEUE_START, QueueSize[Bucket]));
            }, QueueSize.copyOf(), SlotIn.copyOf(), LandAt.copyOf()
        );
        Sim.Time = Time;
        Sim.SourceOn = SourceOn;
        Sim.Closed = Closed;
        Sim.Wet = Wet;
        Sim.WrongHits = WrongHits;
        Sim.SolvedAt = SolvedAt;
        Sim.Pending = Pending;
        Sim.Landing = Landing;
        Sim.Changed = Changed;
        return Sim;
    }

    fun Moving(): Boolean {
        return SourceOn || Pending > 0 || Landing > 0;
    }

    fun Hash(): Long {
        var Result: Long = HASH_START;
        for (Value: Int in Cells) Result = (Result xor Value.toLong()) * HASH_MULTIPLIER;
        for (In: Boolean in SlotIn) Result = (Result xor (if (In) 1L else 0L)) * HASH_MULTIPLIER;
        Result = (Result xor Closed.toLong()) * HASH_MULTIPLIER;
        return (Result xor Wet.toLong()) * HASH_MULTIPLIER;
    }

    fun Step(Flips: Int) {
        if (Flips and WATER_BIT != 0) ToggleSource();
        Time++;
        if (QueueSize[Time and BUCKET_MASK] > 0) RunDue();
        if (Changed) {
            Changed = false;
            CheckOutlets();
        }
        if (Flips and SLOT_BITS != 0) {
            for (Slot: Int in Layout.SlotCell.indices) {
                if (Flips and (1 shl Layout.SlotLever[Slot]) != 0) Toggle(Slot);
            }
        }
        if (Landing > 0) Land();
        if (Closed == 0 && SolvedAt == NEVER) SolvedAt = Time;
    }

    private fun ToggleSource() {
        SourceOn = !SourceOn;
        Put(Layout.Source, if (SourceOn) FLOWING else SOLID, true);
    }

    private fun Toggle(Slot: Int) {
        val Cell: Int = Layout.SlotCell[Slot];
        if (LandAt[Slot] != NEVER) {
            LandAt[Slot] = NEVER;
            Landing--;
            Put(Cell, SOLID, true);
        }
        if (SlotIn[Slot]) {
            Put(Cell, AIR, true);
        } else {
            if (Cells[Cell] >= 0) Put(Cell, AIR, true);
            Cells[Cell] = SOLID;
            Changed = true;
            LandAt[Slot] = Time + LAND;
            Landing++;
        }
        SlotIn[Slot] = !SlotIn[Slot];
    }

    private fun Land() {
        for (Slot: Int in LandAt.indices) {
            if (LandAt[Slot] == Time) {
                LandAt[Slot] = NEVER;
                Landing--;
                Put(Layout.SlotCell[Slot], SOLID, true);
            }
        }
    }

    private fun CheckOutlets() {
        var Now: Int = 0;
        for (Outlet: Int in Layout.Outlets.indices) {
            if (Cells[Layout.Outlets[Outlet]] >= 0) Now = Now or (1 shl Outlet);
        }
        val Arrived: Int = Now and Wet.inv();
        Wet = Now;
        for (Outlet: Int in Layout.Outlets.indices) {
            val Bit: Int = 1 shl Outlet;
            if (Arrived and Bit == 0) continue;
            if (Closed and Bit == 0) WrongHits++;
            Closed = Closed xor Bit;
        }
    }

    private fun Write(Cell: Int, Value: Int) {
        Cells[Cell] = Value;
        Changed = true;
    }

    private fun Put(Cell: Int, Value: Int, Notify: Boolean) {
        val Before: Int = Cells[Cell];
        Write(Cell, Value);
        if (IsFlowing(Value) && !IsFlowing(Before)) Schedule(Cell);
        if (Notify) Nudge(Cell);
    }

    private fun IsFlowing(Value: Int): Boolean {
        return Value >= 0 && Value and FLOWING != 0;
    }

    private fun Schedule(Cell: Int) {
        if (Due[Cell] != NEVER) return;
        val At: Int = Time + RATE;
        Due[Cell] = At;
        val Bucket: Int = At and BUCKET_MASK;
        if (QueueSize[Bucket] == Queue[Bucket].size) Queue[Bucket] = Queue[Bucket].copyOf(Queue[Bucket].size * 2);
        Queue[Bucket][QueueSize[Bucket]++] = Cell;
        Pending++;
    }

    private fun Nudge(Cell: Int) {
        for (Offset: Int in Layout.Nudge) {
            val Other: Int = Cell + Offset;
            val Value: Int = Cells[Other];
            if (Value >= 0 && Value and FLOWING == 0) {
                Write(Other, Value or FLOWING);
                Schedule(Other);
            }
        }
    }

    private fun RunDue() {
        val Bucket: Int = Time and BUCKET_MASK;
        val Count: Int = QueueSize[Bucket];
        val List: IntArray = Queue[Bucket];
        Pending -= Count;
        QueueSize[Bucket] = 0;
        var Ready: Int = 0;
        for (Index: Int in 0 until Count) {
            val Cell: Int = List[Index];
            if (Due[Cell] == Time) {
                Due[Cell] = NEVER;
                List[Ready++] = Cell;
            }
        }
        for (Index: Int in 0 until Ready) {
            val Cell: Int = List[Index];
            if (IsFlowing(Cells[Cell])) Update(Cell);
        }
    }

    private fun Level(Cell: Int): Int {
        val Value: Int = Cells[Cell];
        return if (Value >= 0) Value and LEVEL_BITS else -1;
    }

    private fun Blocked(Cell: Int): Boolean {
        return Cells[Cell] == SOLID;
    }

    private fun Lowest(Cell: Int, Current: Int): Int {
        var Found: Int = Level(Cell);
        if (Found < 0) return Current;
        if (Found == 0) Adjacent++;
        if (Found >= FALLING) Found = 0;
        return if (Current >= 0 && Found >= Current) Current else Found;
    }

    private fun Update(Cell: Int) {
        val Width: Int = Layout.Width;
        var Own: Int = Cells[Cell] and LEVEL_BITS;
        if (Own > 0) {
            var Low: Int = -100;
            Adjacent = 0;
            for (Offset: Int in Layout.Sideways) Low = Lowest(Cell + Offset, Low);
            var Next: Int = Low + 1;
            if (Next >= FALLING || Low < 0) Next = -1;
            val Above: Int = Level(Cell + Width);
            if (Above >= 0) Next = if (Above >= FALLING) Above else Above + FALLING;
            if (Adjacent >= 2 && (Blocked(Cell - Width) || Level(Cell - Width) == 0)) Next = 0;
            if (Next == Own) {
                Write(Cell, Own);
            } else {
                Own = Next;
                if (Next < 0) {
                    Put(Cell, AIR, true);
                } else {
                    Put(Cell, Next or FLOWING, false);
                    Schedule(Cell);
                    Nudge(Cell);
                }
            }
        } else {
            Write(Cell, Own);
        }
        if (Own < 0) return;
        val Below: Int = Cell - Width;
        if (Cells[Below] == AIR) {
            Pour(Below, if (Own >= FALLING) Own else Own + FALLING);
        } else if (Own == 0 || Blocked(Below)) {
            val Ways: Int = Ways(Cell);
            val Spread: Int = if (Own >= FALLING) 1 else Own + 1;
            if (Spread >= FALLING) return;
            for (Offset: Int in Layout.Spread) {
                if (Ways and WayBit(Offset) != 0) Pour(Cell + Offset, Spread);
            }
        }
    }

    private fun Pour(Cell: Int, Level: Int) {
        if (Cells[Cell] == AIR) Put(Cell, Level or FLOWING, true);
    }

    private fun WayBit(Offset: Int): Int {
        return if (Offset > 0) 1 else 2;
    }

    private fun Passable(Cell: Int): Boolean {
        if (Blocked(Cell)) return false;
        val Value: Int = Cells[Cell];
        return Value < 0 || Value and LEVEL_BITS != 0;
    }

    private fun Ways(Cell: Int): Int {
        var Best: Int = FAR;
        var Found: Int = 0;
        for (Offset: Int in Layout.Sideways) {
            val Other: Int = Cell + Offset;
            if (!Passable(Other)) continue;
            val Cost: Int = if (Blocked(Other - Layout.Width)) Slope(Other, 1, -Offset) else 0;
            if (Cost < Best) Found = 0;
            if (Cost <= Best) {
                Found = Found or WayBit(Offset);
                Best = Cost;
            }
        }
        return Found;
    }

    private fun Slope(Cell: Int, Distance: Int, Back: Int): Int {
        var Best: Int = FAR;
        for (Offset: Int in Layout.Sideways) {
            if (Offset == Back) continue;
            val Other: Int = Cell + Offset;
            if (!Passable(Other)) continue;
            if (!Blocked(Other - Layout.Width)) return Distance;
            if (Distance < REACH) {
                val Cost: Int = Slope(Other, Distance + 1, -Offset);
                if (Cost < Best) Best = Cost;
            }
        }
        return Best;
    }
}
