package dev.sirplancake.client.module.dungeons.solver;

object BoulderSolver {
    const val ROWS: Int = 7;
    const val COLUMNS: Int = 7;
    const val CELLS: Int = ROWS * COLUMNS;
    const val ENTRANCE: Int = CELLS - 1 - COLUMNS / 2;
    private const val PLAYER_SHIFT: Int = CELLS;
    private const val BOARD: Long = (1L shl CELLS) - 1;
    private const val TOP: Long = (1L shl COLUMNS) - 1;
    private const val LEFT: Long = BOARD / TOP;
    private const val RIGHT: Long = LEFT shl (COLUMNS - 1);
    private const val UNREACHABLE: Int = -1;
    private val STEPS: IntArray = intArrayOf(-COLUMNS, -1, 1, COLUMNS);

    class Move(val From: Int, val Rock: Int);

    fun Position(Boulders: Long, Standing: Int): Long {
        val Start: Int = if (Boulders ushr Standing and 1L == 0L) Standing else ENTRANCE;
        return State(Boulders, Reach(Boulders, Start));
    }

    fun FirstPush(Position: Long): Move? {
        val Search: BoulderSearch = BoulderSearch();
        val Boulders: Long = Position and BOARD;
        Search.Add(Position, 0, PushesLeft(Boulders, Reach(Boulders, (Position ushr PLAYER_SHIFT).toInt())), null);
        while (Search.Next()) {
            val Rocks: Long = Search.State and BOARD;
            val Region: Long = Reach(Rocks, (Search.State ushr PLAYER_SHIFT).toInt());
            if (Region and TOP != 0L) return Search.First;
            for (Step: Int in STEPS) Expand(Search, Rocks, Region, Step);
        }
        return null;
    }

    private fun Expand(Search: BoulderSearch, Rocks: Long, Region: Long, Step: Int) {
        var Targets: Long = Pushable(Rocks, Region, Rocks.inv() and BOARD, Step);
        while (Targets != 0L) {
            val Target: Int = Targets.countTrailingZeroBits();
            Targets = Targets and (Targets - 1);
            val Moved: Long = Rocks xor (1L shl Target) xor (1L shl (Target + Step));
            val Reached: Long = Reach(Moved, Target);
            Search.Add(State(Moved, Reached), Search.Pushes + 1, PushesLeft(Moved, Reached), Search.First ?: Move(Target - Step, Target));
        }
    }

    private fun PushesLeft(Rocks: Long, Start: Long): Int {
        var Region: Long = Start;
        var Pushes: Int = 0;
        while (Region and TOP == 0L) {
            val Open: Long = (Rocks.inv() and BOARD) or Region;
            var Cleared: Long = 0L;
            for (Step: Int in STEPS) Cleared = Cleared or Pushable(Rocks, Region, Open, Step);
            if (Cleared and Region.inv() == 0L) return UNREACHABLE;
            Region = Spread(Region or Cleared, Open or Cleared);
            Pushes++;
        }
        return Pushes;
    }

    private fun Pushable(Rocks: Long, Region: Long, Open: Long, Step: Int): Long {
        return Rocks and Shift(Region, Step) and Shift(Open, -Step);
    }

    private fun Reach(Rocks: Long, From: Int): Long {
        return Spread(1L shl From, Rocks.inv() and BOARD);
    }

    private fun Spread(Start: Long, Open: Long): Long {
        var Region: Long = Start;
        while (true) {
            val Around: Long = Shift(Region, -COLUMNS) or Shift(Region, -1) or Shift(Region, 1) or Shift(Region, COLUMNS);
            val Next: Long = Region or (Around and Open);
            if (Next == Region) return Region;
            Region = Next;
        }
    }

    private fun Shift(Cells: Long, Step: Int): Long {
        return when (Step) {
            -1 -> (Cells and LEFT.inv()) ushr 1;
            1 -> (Cells and RIGHT.inv()) shl 1;
            -COLUMNS -> Cells ushr COLUMNS;
            else -> (Cells shl COLUMNS) and BOARD;
        };
    }

    private fun State(Boulders: Long, Region: Long): Long {
        return Boulders or (Region.countTrailingZeroBits().toLong() shl PLAYER_SHIFT);
    }
}
