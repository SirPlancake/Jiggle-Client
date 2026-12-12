package dev.sirplancake.client.module.dungeons.solver;

import java.util.PriorityQueue;

object WaterBoardSolver {
    const val STEP: Int = 5;
    private const val WIDTH: Int = 600;
    private const val HORIZON: Int = 800;
    private const val EXTRA: Int = 30;
    private const val CANDIDATES: Int = 24;
    private const val OPENED_WEIGHT: Int = 1000;
    private const val WRONG_WEIGHT: Int = 1500;
    private const val FLIP_WEIGHT: Int = 2;
    private const val UNREACHABLE: Int = 200;
    private const val PER_GROUP: Int = 6;
    private const val SLOT_COST: Int = 3;
    private val SHIFTS: IntArray = intArrayOf(-4, -2, 2, 4);

    class Flip(val Tick: Int, val Lever: Int);

    class Plan(val Flips: List<Flip>, val SolvedAt: Int);

    private class Trail(val Item: Flip, val Parent: Trail?);

    private class Node(val Sim: WaterBoardSim, val Trail: Trail?, val Flips: Int, val Score: Int);

    fun Solve(Root: WaterBoardSim, Fresh: Boolean, Stop: () -> Boolean): Plan? {
        val Levers: List<Int> = Root.Layout.SlotLever.distinct().sorted();
        val Need: Int = Root.Closed;
        var Beam: List<Node> = Roots(Root, Fresh, Levers);
        val Found: MutableList<Plan> = mutableListOf();
        var Deadline: Int = Root.Time + HORIZON;
        val Distances: IntArray = IntArray(Root.Cells.size);
        val Movable: BooleanArray = BooleanArray(Root.Cells.size);
        for (Cell: Int in Root.Layout.SlotCell) Movable[Cell] = true;
        val First: IntArray = IntArray(Levers.size) {
            Index: Int -> Root.Layout.SlotLever.indexOf(Levers[Index]);
        };
        while (Beam.isNotEmpty() && Beam[0].Sim.Time < Deadline && !Stop()) {
            val Seen: HashSet<Long> = HashSet();
            val Next: MutableList<Node> = mutableListOf();
            for (Parent: Node in Beam) {
                for (Lever: Int in listOf(-1) + Levers) {
                    val Sim: WaterBoardSim = Parent.Sim.Copy();
                    val Tick: Int = Sim.Time;
                    Sim.Step(if (Lever < 0) 0 else 1 shl Lever);
                    for (Index: Int in 1 until STEP) Sim.Step(0);
                    val Trail: Trail? = if (Lever < 0) Parent.Trail else Trail(Flip(Tick, Lever), Parent.Trail);
                    val Flips: Int = Parent.Flips + if (Lever < 0) 0 else 1;
                    if (Sim.SolvedAt != WaterBoardSim.NEVER) {
                        if (Found.isEmpty()) Deadline = minOf(Deadline, Sim.Time + EXTRA);
                        Found.add(Plan(Unroll(Trail), Sim.SolvedAt));
                        continue;
                    }
                    if (!Sim.Moving()) continue;
                    if (!Seen.add(Sim.Hash())) continue;
                    Next.add(Node(Sim, Trail, Flips, Score(Sim, Need, Flips, Distances, Movable)));
                }
            }
            Beam = Keep(Next, First);
        }
        if (Found.isEmpty()) return null;
        val Ordered: List<Plan> = Found.sortedWith(compareBy({
            Item: Plan -> Item.SolvedAt;
        }, {
            Item: Plan -> Item.Flips.size;
        }));
        return Pick(Root, Fresh, Ordered.take(CANDIDATES));
    }

    fun Replay(Root: WaterBoardSim, Flips: List<Flip>, Until: Int): WaterBoardSim {
        val Sim: WaterBoardSim = Root.Copy();
        val Bits: HashMap<Int, Int> = HashMap();
        for (Item: Flip in Flips) {
            Bits.merge(Item.Tick, 1 shl Item.Lever) {
                A: Int, B: Int -> A xor B;
            };
        }
        while (Sim.Time < Until && Sim.SolvedAt == WaterBoardSim.NEVER) Sim.Step(Bits[Sim.Time] ?: 0);
        return Sim;
    }

    private fun Roots(Root: WaterBoardSim, Fresh: Boolean, Levers: List<Int>): List<Node> {
        if (!Fresh) return listOf(Node(Root.Copy(), null, 0, 0));
        val Roots: MutableList<Node> = mutableListOf();
        for (Mask: Int in 0 until (1 shl Levers.size)) {
            var Trail: Trail? = null;
            var Bits: Int = WaterBoardSim.WATER_BIT;
            for (Index: Int in Levers.indices) {
                if (Mask and (1 shl Index) == 0) continue;
                Trail = Trail(Flip(Root.Time, Levers[Index]), Trail);
                Bits = Bits or (1 shl Levers[Index]);
            }
            Trail = Trail(Flip(Root.Time, WaterBoardSim.WATER_LEVER), Trail);
            val Sim: WaterBoardSim = Root.Copy();
            Sim.Step(Bits);
            for (Index: Int in 1 until STEP) Sim.Step(0);
            Roots.add(Node(Sim, Trail, Integer.bitCount(Mask), 0));
        }
        return Roots;
    }

    private fun Pick(Root: WaterBoardSim, Fresh: Boolean, Candidates: List<Plan>): Plan {
        var Best: Plan = Candidates[0];
        var BestHeld: Int = -1;
        for (Candidate: Plan in Candidates) {
            val Held: Int = Robustness(Root, Fresh, Candidate);
            if (Held > BestHeld) {
                Best = Candidate;
                BestHeld = Held;
            }
        }
        return Best;
    }

    private fun Robustness(Root: WaterBoardSim, Fresh: Boolean, Candidate: Plan): Int {
        var Held: Int = 0;
        val Limit: Int = Candidate.SolvedAt + EXTRA;
        for (Index: Int in Candidate.Flips.indices) {
            val Item: Flip = Candidate.Flips[Index];
            if (Fresh && Item.Tick == Root.Time) continue;
            for (Shift: Int in SHIFTS) {
                val Moved: Int = maxOf(Root.Time, Item.Tick + Shift);
                val Flips: List<Flip> = Candidate.Flips.mapIndexed {
                    Other: Int, Entry: Flip -> if (Other == Index) Flip(Moved, Entry.Lever) else Entry;
                };
                if (Replay(Root, Flips, Limit).SolvedAt != WaterBoardSim.NEVER) Held++;
            }
        }
        return Held;
    }

    private fun Keep(Nodes: List<Node>, First: IntArray): List<Node> {
        val Counts: HashMap<Int, Int> = HashMap();
        val Kept: MutableList<Node> = mutableListOf();
        for (Item: Node in Nodes.sortedByDescending {
            Entry: Node -> Entry.Score;
        }) {
            if (Kept.size >= WIDTH) break;
            val Group: Int = Group(Item.Sim, First);
            val Count: Int = Counts[Group] ?: 0;
            if (Count >= PER_GROUP) continue;
            Counts[Group] = Count + 1;
            Kept.add(Item);
        }
        return Kept;
    }

    private fun Group(Sim: WaterBoardSim, First: IntArray): Int {
        var Group: Int = Sim.Closed;
        for (Index: Int in First.indices) {
            if (Sim.SlotIn[First[Index]]) Group = Group or (1 shl (Index + Sim.Layout.Outlets.size));
        }
        return Group;
    }

    private fun Unroll(Last: Trail?): List<Flip> {
        val Flips: MutableList<Flip> = mutableListOf();
        var Current: Trail? = Last;
        while (Current != null) {
            Flips.add(Current.Item);
            Current = Current.Parent;
        }
        Flips.reverse();
        return Flips;
    }

    private fun Score(Sim: WaterBoardSim, Need: Int, Flips: Int, Distances: IntArray, Movable: BooleanArray): Int {
        val Outlets: Int = Sim.Layout.Outlets.size;
        val All: Int = (1 shl Outlets) - 1;
        val Opened: Int = Integer.bitCount(Need and Sim.Closed.inv());
        val Broken: Int = Integer.bitCount(Need.inv() and Sim.Closed and All);
        var Score: Int = OPENED_WEIGHT * (Opened - Broken) - WRONG_WEIGHT * Sim.WrongHits - FLIP_WEIGHT * Flips;
        for (Outlet: Int in 0 until Outlets) {
            if (Sim.Closed and (1 shl Outlet) == 0) continue;
            Score -= Reach(Sim, Sim.Layout.Outlets[Outlet], Distances, Movable);
        }
        return Score;
    }

    private fun Reach(Sim: WaterBoardSim, Target: Int, Distances: IntArray, Movable: BooleanArray): Int {
        val Cells: IntArray = Sim.Cells;
        val Width: Int = Sim.Layout.Width;
        Distances.fill(Int.MAX_VALUE);
        Distances[Target] = 0;
        val Frontier: PriorityQueue<Long> = PriorityQueue();
        Frontier.add(Target.toLong());
        while (Frontier.isNotEmpty()) {
            val Entry: Long = Frontier.poll();
            val Cell: Int = (Entry and 0xFFFFFFFFL).toInt();
            val Distance: Int = (Entry shr 32).toInt();
            if (Distance > Distances[Cell]) continue;
            if (Cells[Cell] >= 0) return Distance;
            for (From: Int in intArrayOf(Cell + Width, Cell - 1, Cell + 1)) {
                if (From < 0 || From >= Cells.size || Sim.Layout.Walls[From]) continue;
                if (From != Cell + Width && Cells[From - Width] != WaterBoardSim.SOLID) continue;
                val Cost: Int = Distance + 1 + if (Cells[From] == WaterBoardSim.SOLID && Movable[From]) SLOT_COST else 0;
                if (Cost >= Distances[From]) continue;
                Distances[From] = Cost;
                Frontier.add((Cost.toLong() shl 32) or From.toLong());
            }
        }
        return UNREACHABLE;
    }
}
