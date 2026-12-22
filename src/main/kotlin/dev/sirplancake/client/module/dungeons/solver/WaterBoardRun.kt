package dev.sirplancake.client.module.dungeons.solver;

class WaterBoardRun(val Sim: WaterBoardSim, Flips: List<WaterBoardSolver.Flip>?) {
    companion object {
        private const val CLICK_GAP: Int = 8;
        private const val CHECK_EVERY: Int = 5;
        private const val CHECK_AHEAD: Int = 800;
    }

    var Remaining: List<WaterBoardSolver.Flip> = Flips ?: listOf()
        private set;
    var NeedsPlan: Boolean = Flips == null
        private set;
    private var Held: Int = 0;
    private var CheckedAt: Int = 0;

    fun Accept(Flips: List<WaterBoardSolver.Flip>) {
        Remaining = Flips;
        NeedsPlan = false;
    }

    fun Advance(Flipped: Int, Ticks: Int, Delay: Int) {
        Held = Held xor Flipped;
        for (Index: Int in 0 until Ticks) {
            Sim.Step(Held);
            Held = 0;
        }
        if (NeedsPlan) return;
        val Clicked: Boolean = Flipped and WaterBoardSim.SLOT_BITS != 0;
        if (Clicked) Remove(Flipped);
        if (Clicked || Late()) Check(Delay);
    }

    private fun Remove(Flipped: Int) {
        for (Lever: Int in 0 until WaterBoardSim.WATER_LEVER) {
            if (Flipped and (1 shl Lever) == 0) continue;
            val Match: WaterBoardSolver.Flip = Remaining.firstOrNull {
                Item: WaterBoardSolver.Flip -> Item.Lever == Lever;
            } ?: continue;
            Remaining = Remaining - Match;
        }
    }

    private fun Late(): Boolean {
        val Next: WaterBoardSolver.Flip = Remaining.firstOrNull() ?: return false;
        return Next.Tick < Sim.Time && Sim.Time - CheckedAt >= CHECK_EVERY;
    }

    private fun Check(Delay: Int) {
        CheckedAt = Sim.Time;
        var Earliest: Int = Sim.Time + Delay;
        val Shifted: MutableList<WaterBoardSolver.Flip> = mutableListOf();
        if (Held != 0) Earliest++;
        for (Item: WaterBoardSolver.Flip in Remaining) {
            val At: Int = maxOf(Item.Tick, Earliest);
            Shifted.add(WaterBoardSolver.Flip(At, Item.Lever));
            Earliest = At + CLICK_GAP;
        }
        NeedsPlan = !Solves(Shifted);
        if (NeedsPlan) Remaining = listOf();
    }

    private fun Solves(Flips: List<WaterBoardSolver.Flip>): Boolean {
        if (Sim.SolvedAt != WaterBoardSim.NEVER) return true;
        val Root: WaterBoardSim = Sim.Copy();
        if (Held != 0) Root.Step(Held);
        return WaterBoardSolver.Replay(Root, Flips, Sim.Time + CHECK_AHEAD).SolvedAt != WaterBoardSim.NEVER;
    }
}
