package dev.sirplancake.client.module.dungeons.solver;

import java.util.PriorityQueue;
import java.util.Random;
import kotlin.math.hypot;

object WaterBoardSolver {
    const val STEP: Int = 5;
    private const val WIDTH: Int = 600;
    private const val HORIZON: Int = 800;
    private const val EXTRA: Int = 120;
    private const val CANDIDATES: Int = 60;
    private const val FINALISTS: Int = 6;
    private const val GAP: Int = 20;
    private const val REACH: Double = 6.0;
    private const val WALK_SPEED: Double = 0.28;
    private const val CLICK_GAP: Int = 8;
    private const val EARLIEST: Int = -3;
    private const val LATEST: Int = 22;
    private const val QUICK_TRIALS: Int = 16;
    private const val FULL_TRIALS: Int = 60;
    private const val SEED: Long = 7L;
    private const val CLICK_COST: Double = 0.04;
    private const val TICK_COST: Double = 0.0003;
    private const val OPENED_WEIGHT: Int = 1000;
    private const val WRONG_WEIGHT: Int = 1500;
    private const val FLIP_WEIGHT: Int = 12;
    private const val UNREACHABLE: Int = 200;
    private const val PER_GROUP: Int = 6;
    private const val WIDE_WIDTH: Int = 2400;
    private const val WIDE_PER_GROUP: Int = 32;
    private const val SLOT_COST: Int = 3;
    private val SHIFTS: IntArray = intArrayOf(-10, -5, 5, 10);
    private val LEVER_X: IntArray = intArrayOf(20, 20, 20, 10, 10, 10, 15);
    private val LEVER_Z: IntArray = intArrayOf(20, 15, 10, 20, 15, 10, 5);

    class Flip(val Tick: Int, val Lever: Int);

    class Plan(val Flips: List<Flip>, val SolvedAt: Int);

    private class Trail(val Item: Flip, val Parent: Trail?);

    private class Node(val Sim: WaterBoardSim, val Trail: Trail?, val Flips: Int, val LastAt: Int, val Last: Int, val Score: Int);

    fun Solve(Root: WaterBoardSim, Fresh: Boolean, Stop: () -> Boolean): Plan? {
        val Quick: Plan? = Search(Root, Fresh, WIDTH, PER_GROUP, Stop);
        if (Quick != null || !Fresh || Stop()) return Quick;
        return Search(Root, true, WIDE_WIDTH, WIDE_PER_GROUP, Stop);
    }

    private fun Search(Root: WaterBoardSim, Fresh: Boolean, Limit: Int, PerGroup: Int, Stop: () -> Boolean): Plan? {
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
                    if (Lever >= 0 && Parent.Sim.Time - Parent.LastAt < Walk(Parent.Last, Lever)) continue;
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
                    val LastAt: Int = if (Lever < 0) Parent.LastAt else Tick;
                    val Last: Int = if (Lever < 0) Parent.Last else Lever;
                    if (!Seen.add((Sim.Hash() * 31 + minOf(Sim.Time - LastAt, GAP * 2)) * 31 + Last)) continue;
                    Next.add(Node(Sim, Trail, Flips, LastAt, Last, Score(Sim, Need, Flips, Distances, Movable)));
                }
            }
            Beam = Keep(Next, First, Limit, PerGroup);
        }
        if (Found.isEmpty()) return null;
        val Ordered: List<Plan> = Found.sortedWith(compareBy({
            Item: Plan -> Timed(Root, Item);
        }, {
            Item: Plan -> Item.SolvedAt;
        }));
        return Pick(Root, Ordered.take(CANDIDATES));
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
        if (!Fresh) return listOf(Node(Root.Copy(), null, 0, Root.Time, -1, 0));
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
            Roots.add(Node(Sim, Trail, 0, Root.Time, WaterBoardSim.WATER_LEVER, 0));
        }
        return Roots;
    }

    private fun Walk(From: Int, To: Int): Int {
        if (From < 0) return 0;
        val Distance: Double = hypot((LEVER_X[From] - LEVER_X[To]).toDouble(), (LEVER_Z[From] - LEVER_Z[To]).toDouble());
        return maxOf(GAP, ((Distance - REACH) / WALK_SPEED).toInt());
    }

    private fun Spaced(Flips: List<Flip>, Start: Int): Boolean {
        return Flips.zipWithNext().all {
            (Before: Flip, After: Flip) -> After.Tick <= Start || After.Tick - Before.Tick >= Walk(Before.Lever, After.Lever);
        };
    }

    private fun Timed(Root: WaterBoardSim, Item: Plan): Int {
        return Item.Flips.count {
            Entry: Flip -> Entry.Tick > Root.Time;
        };
    }

    private fun Pick(Root: WaterBoardSim, Candidates: List<Plan>): Plan {
        val Finalists: List<Plan> = Candidates.sortedByDescending {
            Item: Plan -> Rate(Root, Item, QUICK_TRIALS);
        }.take(FINALISTS);
        return Finalists.map {
            Item: Plan -> Center(Root, Item);
        }.maxBy {
            Item: Plan -> Rate(Root, Item, FULL_TRIALS);
        };
    }

    private fun Center(Root: WaterBoardSim, Start: Plan): Plan {
        var Best: Plan = Start;
        var BestRate: Double = Rate(Root, Best, FULL_TRIALS);
        for (Index: Int in Start.Flips.indices) {
            if (Start.Flips[Index].Tick <= Root.Time) continue;
            for (Shift: Int in SHIFTS) {
                val Moved: Plan = Move(Root, Best, Index, Shift) ?: continue;
                val Result: Double = Rate(Root, Moved, FULL_TRIALS);
                if (Result <= BestRate) continue;
                Best = Moved;
                BestRate = Result;
            }
        }
        return Best;
    }

    private fun Move(Root: WaterBoardSim, From: Plan, Index: Int, Shift: Int): Plan? {
        val Flips: List<Flip> = From.Flips.mapIndexed {
            Other: Int, Entry: Flip -> if (Other == Index) Flip(Entry.Tick + Shift, Entry.Lever) else Entry;
        };
        if (Flips[Index].Tick <= Root.Time || !Spaced(Flips, Root.Time)) return null;
        val Solved: Int = Replay(Root, Flips, From.SolvedAt + EXTRA).SolvedAt;
        return if (Solved == WaterBoardSim.NEVER) null else Plan(Flips, Solved);
    }

    private fun Rate(Root: WaterBoardSim, Item: Plan, Trials: Int): Double {
        val Dice: Random = Random(SEED);
        var Solved: Int = 0;
        for (Trial: Int in 0 until Trials) {
            var Last: Int = Root.Time - CLICK_GAP;
            val Flips: List<Flip> = Item.Flips.map {
                Entry: Flip ->
                if (Entry.Tick <= Root.Time) return@map Entry;
                Last = maxOf(Root.Time + 1, Last + CLICK_GAP, Entry.Tick + EARLIEST + Dice.nextInt(LATEST - EARLIEST + 1));
                Flip(Last, Entry.Lever);
            };
            if (Replay(Root, Flips, Item.SolvedAt + EXTRA).SolvedAt != WaterBoardSim.NEVER) Solved++;
        }
        return Solved.toDouble() / Trials - CLICK_COST * Timed(Root, Item) - TICK_COST * (Item.SolvedAt - Root.Time);
    }

    private fun Keep(Nodes: List<Node>, First: IntArray, Limit: Int, PerGroup: Int): List<Node> {
        val Counts: HashMap<Int, Int> = HashMap();
        val Kept: MutableList<Node> = mutableListOf();
        for (Item: Node in Nodes.sortedByDescending {
            Entry: Node -> Entry.Score;
        }) {
            if (Kept.size >= Limit) break;
            val Group: Int = Group(Item.Sim, First);
            val Count: Int = Counts[Group] ?: 0;
            if (Count >= PerGroup) continue;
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
