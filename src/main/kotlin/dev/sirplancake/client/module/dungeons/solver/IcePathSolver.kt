package dev.sirplancake.client.module.dungeons.solver;

object IcePathSolver {
    private val STEPS: Array<IntArray> = arrayOf(intArrayOf(1, 0), intArrayOf(-1, 0), intArrayOf(0, 1), intArrayOf(0, -1));

    fun Solve(Blocked: Array<BooleanArray>, Start: Int, Goal: Int): List<Int> {
        val Size: Int = Blocked.size;
        val Parents: MutableMap<Int, Int> = HashMap();
        val Queue: ArrayDeque<Int> = ArrayDeque();
        Parents[Start] = Start;
        Queue.addLast(Start);
        while (Queue.isNotEmpty()) {
            val Current: Int = Queue.removeFirst();
            if (Current == Goal) return Trace(Parents, Current);
            for (Step: IntArray in STEPS) {
                val Stop: Int = Slide(Blocked, Current / Size, Current % Size, Step);
                if (Stop in Parents) continue;
                Parents[Stop] = Current;
                Queue.addLast(Stop);
            }
        }
        return listOf();
    }

    private fun Slide(Blocked: Array<BooleanArray>, StartX: Int, StartZ: Int, Step: IntArray): Int {
        val Size: Int = Blocked.size;
        var X: Int = StartX;
        var Z: Int = StartZ;
        while (true) {
            val NextX: Int = X + Step[0];
            val NextZ: Int = Z + Step[1];
            if (NextX < 0 || NextZ < 0 || NextX >= Size || NextZ >= Size || Blocked[NextX][NextZ]) return X * Size + Z;
            X = NextX;
            Z = NextZ;
        }
    }

    private fun Trace(Parents: Map<Int, Int>, End: Int): List<Int> {
        val Result: MutableList<Int> = mutableListOf();
        var Current: Int = End;
        while (true) {
            Result.add(0, Current);
            val Parent: Int = Parents.getValue(Current);
            if (Parent == Current) return Result;
            Current = Parent;
        }
    }
}
