package dev.sirplancake.client.module.dungeons.solver;

class BeamMatcher(private val Costs: Array<DoubleArray>) {
    companion object {
        private const val ALONE: Double = 3.0;
        private const val MAX_STEPS: Int = 20_000;
        private const val FREE: Int = -1;
    }

    private val Partners: IntArray = IntArray(Costs.size) { FREE };
    private var Best: IntArray = Partners.copyOf();
    private var BestCost: Double = Double.MAX_VALUE;
    private var Steps: Int = 0;

    fun Match(): List<Pair<Int, Int>> {
        Place(0, 0.0);
        return Best.indices.filter {
            Index: Int -> Best[Index] > Index;
        }.map {
            Index: Int -> Pair(Index, Best[Index]);
        }.sortedBy {
            Found: Pair<Int, Int> -> Costs[Found.first][Found.second];
        };
    }

    private fun Place(From: Int, Cost: Double) {
        if (Cost >= BestCost || Steps++ >= MAX_STEPS) return;
        var Index: Int = From;
        while (Index < Partners.size && Partners[Index] != FREE) Index++;
        if (Index == Partners.size) {
            BestCost = Cost;
            Best = Partners.copyOf();
            return;
        }
        for (Other: Int in Options(Index)) {
            Partners[Index] = Other;
            Partners[Other] = Index;
            Place(Index + 1, Cost + Costs[Index][Other]);
            Partners[Index] = FREE;
            Partners[Other] = FREE;
        }
        Place(Index + 1, Cost + ALONE);
    }

    private fun Options(Index: Int): List<Int> {
        return (Index + 1 until Partners.size).filter {
            Other: Int -> Partners[Other] == FREE && Costs[Index][Other] < ALONE * 2;
        }.sortedBy {
            Other: Int -> Costs[Index][Other];
        };
    }
}
