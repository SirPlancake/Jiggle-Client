package dev.sirplancake.client.module.dungeons.solver;

object BoulderSolver {
    const val ROWS: Int = 7;
    const val COLUMNS: Int = 7;
    const val PLAYER_ROW: Int = ROWS - 1;
    private const val CELLS: Int = ROWS * COLUMNS;
    private const val STATE_LIMIT: Int = 2_000_000;
    private const val PLAYER_SHIFT: Int = CELLS;
    private const val BOULDER_MASK: Long = (1L shl PLAYER_SHIFT) - 1;
    private val STEPS: Array<IntArray> = arrayOf(intArrayOf(-1, 0), intArrayOf(0, -1), intArrayOf(0, 1), intArrayOf(1, 0));

    class Move(val From: Int, val Rock: Int);

    private class Push(val Parent: Long, val Move: Move);

    fun FirstPush(Boulders: Long): Move? {
        val Start: Long = State(Boulders, Canonical(Boulders, Index(PLAYER_ROW, 0)));
        val Parents: MutableMap<Long, Push?> = HashMap();
        val Queue: ArrayDeque<Long> = ArrayDeque();
        Parents[Start] = null;
        Queue.addLast(Start);
        while (Queue.isNotEmpty() && Parents.size < STATE_LIMIT) {
            val Current: Long = Queue.removeFirst();
            val Rocks: Long = Current and BOULDER_MASK;
            val Region: BooleanArray = Reach(Rocks, Player(Current));
            if (ReachesTop(Region)) return First(Parents, Current);
            for (Cell: Int in 0 until CELLS) {
                if (Region[Cell]) Expand(Parents, Queue, Current, Rocks, Cell);
            }
        }
        return null;
    }

    fun Index(Row: Int, Column: Int): Int {
        return Row * COLUMNS + Column;
    }

    private fun Expand(Parents: MutableMap<Long, Push?>, Queue: ArrayDeque<Long>, Current: Long, Rocks: Long, Cell: Int) {
        for (Step: IntArray in STEPS) {
            val Target: Int = Neighbour(Cell, Step);
            if (Target < 0 || Rocks and (1L shl Target) == 0L) continue;
            val Beyond: Int = Neighbour(Target, Step);
            if (Beyond < 0 || Rocks and (1L shl Beyond) != 0L) continue;
            val Moved: Long = (Rocks and (1L shl Target).inv()) or (1L shl Beyond);
            val Next: Long = State(Moved, Canonical(Moved, Target));
            if (Next in Parents) continue;
            Parents[Next] = Push(Current, Move(Cell, Target));
            Queue.addLast(Next);
        }
    }

    private fun First(Parents: Map<Long, Push?>, End: Long): Move? {
        var Current: Push? = Parents[End];
        var Earliest: Move? = null;
        while (Current != null) {
            Earliest = Current.Move;
            Current = Parents[Current.Parent];
        }
        return Earliest;
    }

    private fun ReachesTop(Region: BooleanArray): Boolean {
        for (Column: Int in 0 until COLUMNS) {
            if (Region[Index(0, Column)]) return true;
        }
        return false;
    }

    private fun Reach(Rocks: Long, From: Int): BooleanArray {
        val Region: BooleanArray = BooleanArray(CELLS);
        val Queue: ArrayDeque<Int> = ArrayDeque();
        Region[From] = true;
        Queue.addLast(From);
        while (Queue.isNotEmpty()) {
            val Cell: Int = Queue.removeFirst();
            for (Step: IntArray in STEPS) {
                val Next: Int = Neighbour(Cell, Step);
                if (Next < 0 || Region[Next] || Rocks and (1L shl Next) != 0L) continue;
                Region[Next] = true;
                Queue.addLast(Next);
            }
        }
        return Region;
    }

    private fun Canonical(Rocks: Long, From: Int): Int {
        val Found: Int = Reach(Rocks, From).indexOfFirst {
            Inside: Boolean -> Inside;
        };
        return if (Found >= 0) Found else From;
    }

    private fun Neighbour(Cell: Int, Step: IntArray): Int {
        val Row: Int = Cell / COLUMNS + Step[0];
        val Column: Int = Cell % COLUMNS + Step[1];
        return if (Row >= 0 && Column >= 0 && Row < ROWS && Column < COLUMNS) Index(Row, Column) else -1;
    }

    private fun State(Boulders: Long, Player: Int): Long {
        return Boulders or (Player.toLong() shl PLAYER_SHIFT);
    }

    private fun Player(State: Long): Int {
        return (State ushr PLAYER_SHIFT).toInt();
    }
}
