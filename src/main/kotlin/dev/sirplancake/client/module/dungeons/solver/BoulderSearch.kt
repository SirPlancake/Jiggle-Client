package dev.sirplancake.client.module.dungeons.solver;

class BoulderSearch {
    companion object {
        private const val STATE_LIMIT: Int = 50_000;
        private const val MAX_PUSHES: Int = 64;
        private const val TABLE_BITS: Int = 17;
        private const val TABLE_SIZE: Int = 1 shl TABLE_BITS;
        private const val SCRAMBLE: Long = -7046029254386353131L;
    }

    var State: Long = 0L
        private set;
    var Pushes: Int = 0
        private set;
    var First: BoulderSolver.Move? = null
        private set;
    private val Slots: IntArray = IntArray(TABLE_SIZE);
    private val States: LongArray = LongArray(STATE_LIMIT + 1);
    private val Depths: IntArray = IntArray(STATE_LIMIT + 1);
    private val Firsts: Array<BoulderSolver.Move?> = arrayOfNulls(STATE_LIMIT + 1);
    private val Following: IntArray = IntArray(STATE_LIMIT + 1);
    private val Waiting: IntArray = IntArray(MAX_PUSHES);
    private var Total: Int = 0;
    private var Size: Int = 0;

    fun Add(Added: Long, Depth: Int, Left: Int, Push: BoulderSolver.Move?) {
        val Slot: Int = Slot(Added);
        val Known: Int = Slots[Slot];
        val Expected: Int = maxOf(Total, Depth + Left);
        if (Known != 0 && Depths[Known] <= Depth || Left < 0 || Expected >= MAX_PUSHES || Size++ >= STATE_LIMIT) return;
        Slots[Slot] = Size;
        States[Size] = Added;
        Depths[Size] = Depth;
        Firsts[Size] = Push;
        Following[Size] = Waiting[Expected];
        Waiting[Expected] = Size;
    }

    fun Next(): Boolean {
        while (Total < MAX_PUSHES && Waiting[Total] == 0) Total++;
        if (Total == MAX_PUSHES || Size > STATE_LIMIT) return false;
        val Node: Int = Waiting[Total];
        Waiting[Total] = Following[Node];
        State = States[Node];
        Pushes = Depths[Node];
        First = Firsts[Node];
        return true;
    }

    private fun Slot(Added: Long): Int {
        var Slot: Int = (Added * SCRAMBLE ushr (Long.SIZE_BITS - TABLE_BITS)).toInt();
        while (Slots[Slot] != 0 && States[Slots[Slot]] != Added) Slot = (Slot + 1) and (TABLE_SIZE - 1);
        return Slot;
    }
}
