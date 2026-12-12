package dev.sirplancake.client.module.dungeons.solver;

object IceFillSolver {
    private const val STEP_LIMIT: Int = 2_000_000;
    private val STEPS: Array<IntArray> = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1));
    private var Steps: Int = 0;

    fun Solve(Open: Array<BooleanArray>, Start: IntArray, End: IntArray): List<IntArray> {
        var Total: Int = 0;
        for (Column: BooleanArray in Open) {
            for (Cell: Boolean in Column) {
                if (Cell) Total++;
            }
        }
        val Visited: Array<BooleanArray> = Array(Open.size) {
            _: Int -> BooleanArray(Open[0].size);
        };
        val Path: MutableList<IntArray> = mutableListOf(Start);
        Visited[Start[0]][Start[1]] = true;
        Steps = 0;
        return if (Search(Open, Visited, Path, End, Total - 1, null)) Path else listOf();
    }

    private fun Search(Open: Array<BooleanArray>, Visited: Array<BooleanArray>, Path: MutableList<IntArray>, End: IntArray, Remaining: Int, Last: IntArray?): Boolean {
        val Current: IntArray = Path.last();
        val AtEnd: Boolean = Current[0] == End[0] && Current[1] == End[1];
        if (Remaining == 0) return AtEnd;
        if (AtEnd || ++Steps > STEP_LIMIT || !Connected(Open, Visited, Current, Remaining)) return false;
        for (Step: IntArray in Ordered(Last)) {
            val X: Int = Current[0] + Step[0];
            val Z: Int = Current[1] + Step[1];
            if (!Free(Open, Visited, X, Z)) continue;
            Visited[X][Z] = true;
            Path.add(intArrayOf(X, Z));
            if (Search(Open, Visited, Path, End, Remaining - 1, Step)) return true;
            Path.removeAt(Path.size - 1);
            Visited[X][Z] = false;
        }
        return false;
    }

    private fun Ordered(Last: IntArray?): List<IntArray> {
        if (Last == null) return STEPS.toList();
        val Result: MutableList<IntArray> = mutableListOf(Last);
        for (Step: IntArray in STEPS) {
            if (Step !== Last) Result.add(Step);
        }
        return Result;
    }

    private fun Connected(Open: Array<BooleanArray>, Visited: Array<BooleanArray>, From: IntArray, Remaining: Int): Boolean {
        val Seen: Array<BooleanArray> = Array(Open.size) {
            _: Int -> BooleanArray(Open[0].size);
        };
        val Queue: ArrayDeque<IntArray> = ArrayDeque();
        var Count: Int = 0;
        Queue.addLast(From);
        while (Queue.isNotEmpty()) {
            val Cell: IntArray = Queue.removeFirst();
            for (Step: IntArray in STEPS) {
                val X: Int = Cell[0] + Step[0];
                val Z: Int = Cell[1] + Step[1];
                if (!Free(Open, Visited, X, Z) || Seen[X][Z]) continue;
                Seen[X][Z] = true;
                Count++;
                Queue.addLast(intArrayOf(X, Z));
            }
        }
        return Count == Remaining;
    }

    private fun Free(Open: Array<BooleanArray>, Visited: Array<BooleanArray>, X: Int, Z: Int): Boolean {
        return X >= 0 && Z >= 0 && X < Open.size && Z < Open[0].size && Open[X][Z] && !Visited[X][Z];
    }
}
