package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.RoomFrame;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

object WaterBoardModule : Module {
    private const val GRID_LEFT: Int = 4;
    private const val GRID_RIGHT: Int = 26;
    private const val GRID_BOTTOM: Int = 56;
    private const val GRID_TOP: Int = 83;
    private const val GRID_WIDTH: Int = GRID_RIGHT - GRID_LEFT + 1;
    private const val BOARD_LEFT: Int = 5;
    private const val BOARD_RIGHT: Int = 25;
    private const val BOARD_BOTTOM: Int = 57;
    private const val BOARD_TOP: Int = 80;
    private const val WATER_TOP: Int = 82;
    private const val OPEN_TOP: Int = 78;
    private const val SPOUT_X: Int = 15;
    private const val SOURCE_Y: Int = 82;
    private const val PLANE_Z: Int = 26;
    private const val BACK_Z: Int = 27;
    private const val PISTON_Z: Int = 28;
    private const val OUTLET_Y: Int = 58;
    private const val GATE_X: Int = 15;
    private const val GATE_Y: Int = 56;
    private const val MIN_SLOTS: Int = 10;
    private const val SCAN_TICKS: Int = 10;
    private const val EARLY: Int = 10;
    private const val LATE: Int = 30;
    private const val LEAD: Int = 20;
    private const val RESYNC: Int = 200;
    private const val CHECK_AHEAD: Int = 800;
    private const val RETRY: Int = 40;
    private const val TICKS_PER_SECOND: Double = 20.0;
    private const val MILLIS_PER_TICK: Int = 50;
    private const val TEXT_LIFT: Double = 0.9;
    private const val INFLATE: Double = 0.002;
    private const val TEXT_COLOR: Int = 0xFFFFFF;
    private const val SHOWN: Int = 3;
    private val OUTLET_X: IntArray = intArrayOf(24, 20, 15, 10, 6);
    private val GATE_Z: IntArray = intArrayOf(19, 18, 17, 16, 15);
    private val LEVERS: List<BlockPos> = listOf(
        BlockPos(20, 61, 20), BlockPos(20, 61, 15), BlockPos(20, 61, 10),
        BlockPos(10, 61, 20), BlockPos(10, 61, 15), BlockPos(10, 61, 10),
        BlockPos(15, 60, 5)
    );
    private val MATERIALS: List<Block> = listOf(
        Blocks.QUARTZ_BLOCK, Blocks.GOLD_BLOCK, Blocks.COAL_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.EMERALD_BLOCK, Blocks.TERRACOTTA
    );
    private val SIDEWAYS_ORDER: List<Direction> = listOf(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    private val SPREAD_ORDER: List<Direction> = listOf(Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST);
    private val NUDGE_ORDER: List<Direction> = listOf(Direction.WEST, Direction.EAST, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH);
    private val WORKER: ExecutorService = Executors.newSingleThreadExecutor {
        Task: Runnable -> Thread(Task, "jiggle-water-board").also {
            Created: Thread -> Created.isDaemon = true;
        };
    };

    override val ID: String = "water_board";
    override val Name: String = "Water Board";
    override val Description: String = "Simulates the water board and shows when to flip each lever.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override var Enabled: Boolean = false;
    private val ClickColor: IntSetting = IntSetting("click_color", 0x5500FF50);
    private val NextColor: IntSetting = IntSetting("next_color", 0x55FFAA00);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    override val Stored: List<Setting<*>> = listOf(ClickColor, NextColor, Tracer);

    private class Board(val Layout: WaterBoardLayout, val SlotIn: BooleanArray, val Water: IntArray);

    private class Mark(val Lever: Int, val Label: String, val Color: Int);

    private var Frame: RoomFrame? = null;
    private var Layout: WaterBoardLayout? = null;
    private var SlotIn: BooleanArray = BooleanArray(0);
    private var Desired: BooleanArray? = null;
    private var Tracker: WaterBoardSim? = null;
    private var Remaining: MutableList<WaterBoardSolver.Flip> = mutableListOf();
    private val Powered: Array<Boolean?> = arrayOfNulls(LEVERS.size);
    private var Planned: Int = -1;
    private var Job: Future<WaterBoardSolver.Plan?>? = null;
    private var JobRoot: WaterBoardSim? = null;
    private var JobFresh: Boolean = false;
    private var Failed: Boolean = false;
    private var RetryAt: Int = 0;
    private var Drift: Int = 0;
    private var Ticks: Int = 0;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: LevelRenderContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to listOf(
            Fixed("Click Color", ColorWidget(ClickColor.Value) {
                Value: Int -> ClickColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Next Color", ColorWidget(NextColor.Value) {
                Value: Int -> NextColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Tracer", SwitchWidget(Tracer.Value) {
                Value: Boolean -> Tracer.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT)
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Player: LocalPlayer? = Game.player;
        if (!Enabled || Level == null || Player == null || !HypixelUtil.IsDungeon()) {
            Reset();
            return;
        }
        val MinX: Int = Dungeon.RoomCorner(Player.x);
        val MinZ: Int = Dungeon.RoomCorner(Player.z);
        val Known: RoomFrame? = Frame;
        if (Known == null || Known.MinX != MinX || Known.MinZ != MinZ) {
            Reset();
            if (Ticks++ % SCAN_TICKS == 0) Frame = Find(Level, MinX, MinZ);
            return;
        }
        if (Layout == null && !Setup(Level, Known)) return;
        val Flipped: Int = ReadLevers(Level, Known);
        val Gates: Int = ReadGates(Level, Known) ?: return;
        Collect();
        val Running: WaterBoardSim? = Tracker;
        if (Running == null) Wait(Flipped, Gates) else Follow(Level, Known, Running, Flipped, Gates);
    }

    private fun Find(Level: ClientLevel, MinX: Int, MinZ: Int): RoomFrame? {
        for (Turn: RoomFrame.Rotation in RoomFrame.Rotation.entries) {
            val Candidate: RoomFrame = RoomFrame(MinX, MinZ, Turn);
            val Matches: Boolean = LEVERS.all {
                Spot: BlockPos -> Level.getBlockState(Candidate.ToActual(Spot)).`is`(Blocks.LEVER);
            };
            if (Matches) return Candidate;
        }
        return null;
    }

    private fun Setup(Level: ClientLevel, Room: RoomFrame): Boolean {
        val Read: Board = ReadBoard(Level, Room) ?: return false;
        val Gates: Int = ReadGates(Level, Room) ?: return false;
        val Flowing: Boolean = Read.Water.any {
            Value: Int -> Value >= 0;
        };
        val SourceOn: Boolean = Read.Water[Cell(SPOUT_X, SOURCE_Y)] >= 0;
        Layout = Read.Layout;
        SlotIn = Read.SlotIn;
        for (Lever: Int in LEVERS.indices) Powered[Lever] = IsPowered(Level.getBlockState(Room.ToActual(LEVERS[Lever])));
        if (Flowing && SourceOn) {
            Tracker = WaterBoardSim.Observed(Read.Layout, Read.SlotIn, Gates, Read.Water, true);
            Replan();
        }
        return true;
    }

    private fun Wait(Flipped: Int, Gates: Int) {
        val Board: WaterBoardLayout = Layout ?: return;
        ToggleSlots(Board, Flipped);
        if (Flipped and WaterBoardSim.WATER_BIT != 0) {
            Begin(Board, Gates);
            return;
        }
        if (Gates != Planned) {
            Planned = Gates;
            Clear();
            if (Gates != 0) Launch(WaterBoardSim.Start(Board, SlotIn, Gates), true);
        }
    }

    private fun Begin(Board: WaterBoardLayout, Gates: Int) {
        val Running: WaterBoardSim = WaterBoardSim.Start(Board, SlotIn, Gates);
        Running.Step(WaterBoardSim.WATER_BIT);
        Tracker = Running;
        Drift = 0;
        val Target: BooleanArray? = Desired;
        Desired = null;
        if (Target == null || !Target.contentEquals(SlotIn) || Job != null) Replan();
    }

    private fun Follow(Level: ClientLevel, Room: RoomFrame, Running: WaterBoardSim, Flipped: Int, Gates: Int) {
        val Before: Int = Running.Time;
        Running.Step(Flipped);
        Layout?.let {
            Board: WaterBoardLayout -> ToggleSlots(Board, Flipped);
        };
        if (Flipped and WaterBoardSim.WATER_BIT != 0 && !Running.SourceOn) {
            Stop();
            return;
        }
        if (Gates == 0) {
            Remaining.clear();
            return;
        }
        var Deviated: Boolean = false;
        for (Lever: Int in 0 until WaterBoardSim.WATER_LEVER) {
            if (Flipped and (1 shl Lever) == 0) continue;
            val Match: WaterBoardSolver.Flip? = Remaining.firstOrNull {
                Item: WaterBoardSolver.Flip -> Item.Lever == Lever && Before >= Item.Tick - EARLY && Before <= Item.Tick + LATE;
            };
            if (Match == null) Deviated = true else Remaining.remove(Match);
        }
        if (!Deviated && Flipped and WaterBoardSim.SLOT_BITS != 0 && !StillSolves(Running)) Deviated = true;
        val Overdue: Boolean = Remaining.any {
            Item: WaterBoardSolver.Flip -> Item.Tick < Running.Time - LATE;
        };
        if (Overdue) Deviated = true;
        Drift = if (Gates != Running.Closed) Drift + 1 else 0;
        if (Drift > RESYNC) {
            Resync(Level, Room, Gates);
            return;
        }
        if (Deviated || (Failed && Job == null && Running.Time >= RetryAt)) Replan();
    }

    private fun StillSolves(Running: WaterBoardSim): Boolean {
        val Shifted: List<WaterBoardSolver.Flip> = Remaining.map {
            Item: WaterBoardSolver.Flip -> WaterBoardSolver.Flip(maxOf(Item.Tick, Running.Time), Item.Lever);
        };
        return WaterBoardSolver.Replay(Running, Shifted, Running.Time + CHECK_AHEAD).SolvedAt != WaterBoardSim.NEVER;
    }

    private fun Resync(Level: ClientLevel, Room: RoomFrame, Gates: Int) {
        val Read: Board = ReadBoard(Level, Room) ?: return;
        SlotIn = Read.SlotIn;
        Tracker = WaterBoardSim.Observed(Read.Layout, Read.SlotIn, Gates, Read.Water, Read.Water[Cell(SPOUT_X, SOURCE_Y)] >= 0);
        Drift = 0;
        Replan();
    }

    private fun Replan() {
        val Running: WaterBoardSim = Tracker ?: return;
        Clear();
        val Base: WaterBoardSim = Running.Copy();
        for (Index: Int in 0 until LEAD + PingTicks()) Base.Step(0);
        Launch(Base, false);
    }

    private fun Launch(Root: WaterBoardSim, Fresh: Boolean) {
        Job?.cancel(true);
        JobRoot = Root;
        JobFresh = Fresh;
        Failed = false;
        Job = WORKER.submit<WaterBoardSolver.Plan?> {
            WaterBoardSolver.Solve(Root, Fresh) {
                Thread.currentThread().isInterrupted;
            };
        };
    }

    private fun Collect() {
        val Running: Future<WaterBoardSolver.Plan?> = Job ?: return;
        if (!Running.isDone) return;
        Job = null;
        val Root: WaterBoardSim = JobRoot ?: return;
        val Result: WaterBoardSolver.Plan? = if (Running.isCancelled) null else runCatching {
            Running.get();
        }.getOrNull();
        if (Result == null) {
            Failed = true;
            RetryAt = (Tracker?.Time ?: 0) + RETRY;
            return;
        }
        if (JobFresh) {
            val Target: BooleanArray = Root.SlotIn.copyOf();
            val Board: WaterBoardLayout = Root.Layout;
            for (Item: WaterBoardSolver.Flip in Result.Flips) {
                if (Item.Tick != Root.Time || Item.Lever == WaterBoardSim.WATER_LEVER) continue;
                for (Slot: Int in Board.SlotCell.indices) {
                    if (Board.SlotLever[Slot] == Item.Lever) Target[Slot] = !Target[Slot];
                }
            }
            Desired = Target;
            Remaining = Result.Flips.filter {
                Item: WaterBoardSolver.Flip -> Item.Tick > Root.Time;
            }.toMutableList();
            return;
        }
        Remaining = Result.Flips.toMutableList();
    }

    private fun ToggleSlots(Board: WaterBoardLayout, Flipped: Int) {
        if (Flipped and WaterBoardSim.SLOT_BITS == 0) return;
        for (Slot: Int in Board.SlotCell.indices) {
            if (Flipped and (1 shl Board.SlotLever[Slot]) != 0) SlotIn[Slot] = !SlotIn[Slot];
        }
    }

    private fun ReadLevers(Level: ClientLevel, Room: RoomFrame): Int {
        var Flipped: Int = 0;
        for (Lever: Int in LEVERS.indices) {
            val Now: Boolean? = IsPowered(Level.getBlockState(Room.ToActual(LEVERS[Lever])));
            val Was: Boolean? = Powered[Lever];
            if (Now != null && Was != null && Now != Was) Flipped = Flipped or (1 shl Lever);
            if (Now != null) Powered[Lever] = Now;
        }
        return Flipped;
    }

    private fun IsPowered(State: BlockState): Boolean? {
        return if (State.`is`(Blocks.LEVER)) State.getValue(LeverBlock.POWERED) else null;
    }

    private fun ReadGates(Level: ClientLevel, Room: RoomFrame): Int? {
        var Closed: Int = 0;
        for (Gate: Int in GATE_Z.indices) {
            val Spot: BlockPos = Room.ToActual(BlockPos(GATE_X, GATE_Y, GATE_Z[Gate]));
            if (!Level.hasChunk(Spot.x shr 4, Spot.z shr 4)) return null;
            if (!Level.getBlockState(Spot).isAir) Closed = Closed or (1 shl Gate);
        }
        return Closed;
    }

    private fun ReadBoard(Level: ClientLevel, Room: RoomFrame): Board? {
        val Size: Int = GRID_WIDTH * (GRID_TOP - GRID_BOTTOM + 1);
        val Walls: BooleanArray = BooleanArray(Size) { true };
        val Water: IntArray = IntArray(Size) { -1 };
        val Slots: MutableList<Int> = mutableListOf();
        val Levers: MutableList<Int> = mutableListOf();
        val In: MutableList<Boolean> = mutableListOf();
        for (Y: Int in BOARD_BOTTOM..WATER_TOP) {
            for (X: Int in BOARD_LEFT..BOARD_RIGHT) {
                val Front: BlockState = Level.getBlockState(Room.ToActual(BlockPos(X, Y, PLANE_Z)));
                if (Front.`is`(Blocks.WATER)) Water[Cell(X, Y)] = Front.getValue(LiquidBlock.LEVEL);
                if (Y > BOARD_TOP) continue;
                val Back: BlockState = Level.getBlockState(Room.ToActual(BlockPos(X, Y, BACK_Z)));
                val Piston: Boolean = Level.getBlockState(Room.ToActual(BlockPos(X, Y, PISTON_Z))).`is`(Blocks.STICKY_PISTON);
                if (Piston && (Front.`is`(Blocks.MOVING_PISTON) || Back.`is`(Blocks.MOVING_PISTON))) return null;
                val FrontLever: Int = MATERIALS.indexOf(Front.block);
                val BackLever: Int = MATERIALS.indexOf(Back.block);
                val Clear: Boolean = Front.isAir || Front.`is`(Blocks.WATER);
                if (Piston && FrontLever >= 0) {
                    Walls[Cell(X, Y)] = false;
                    Slots.add(Cell(X, Y));
                    Levers.add(FrontLever);
                    In.add(true);
                } else if (Piston && BackLever >= 0 && Clear) {
                    Walls[Cell(X, Y)] = false;
                    Slots.add(Cell(X, Y));
                    Levers.add(BackLever);
                    In.add(false);
                } else if (Clear && (Y <= OPEN_TOP || X == SPOUT_X)) {
                    Walls[Cell(X, Y)] = false;
                }
            }
        }
        if (Slots.size < MIN_SLOTS) return null;
        for (Y: Int in OPEN_TOP + 1..SOURCE_Y) Walls[Cell(SPOUT_X, Y)] = false;
        val Layout: WaterBoardLayout = WaterBoardLayout(
            GRID_WIDTH, Walls, Slots.toIntArray(), Levers.toIntArray(), Cell(SPOUT_X, SOURCE_Y),
            IntArray(OUTLET_X.size) {
                Outlet: Int -> Cell(OUTLET_X[Outlet], OUTLET_Y);
            },
            Offsets(Room, SIDEWAYS_ORDER), Offsets(Room, SPREAD_ORDER), Offsets(Room, NUDGE_ORDER)
        );
        return Board(Layout, In.toBooleanArray(), Water);
    }

    private fun Offsets(Room: RoomFrame, Order: List<Direction>): IntArray {
        val Origin: BlockPos = Room.ToActual(BlockPos(GRID_LEFT, 0, PLANE_Z));
        val Step: BlockPos = Room.ToActual(BlockPos(GRID_LEFT + 1, 0, PLANE_Z));
        val Plus: Direction = Direction.getApproximateNearest((Step.x - Origin.x).toFloat(), 0.0f, (Step.z - Origin.z).toFloat());
        return Order.mapNotNull {
            Side: Direction -> when (Side) {
                Plus -> 1;
                Plus.opposite -> -1;
                Direction.DOWN -> -GRID_WIDTH;
                Direction.UP -> GRID_WIDTH;
                else -> null;
            };
        }.toIntArray();
    }

    private fun Cell(X: Int, Y: Int): Int {
        return (Y - GRID_BOTTOM) * GRID_WIDTH + (X - GRID_LEFT);
    }

    private fun PingTicks(): Int {
        val Game: Minecraft = Minecraft.getInstance();
        val Player: LocalPlayer = Game.player ?: return 0;
        val Info: PlayerInfo = Game.connection?.getPlayerInfo(Player.uuid) ?: return 0;
        return Info.latency / MILLIS_PER_TICK;
    }

    private fun Clear() {
        Job?.cancel(true);
        Job = null;
        JobRoot = null;
        Desired = null;
        Failed = false;
        Remaining = mutableListOf();
    }

    private fun Stop() {
        Clear();
        Tracker = null;
        Layout = null;
        Planned = -1;
    }

    private fun Reset() {
        Stop();
        Frame = null;
        Powered.fill(null);
    }

    private fun Marks(): List<Mark> {
        val Marks: MutableList<Mark> = mutableListOf();
        val Running: WaterBoardSim? = Tracker;
        val Target: BooleanArray? = Desired;
        val Board: WaterBoardLayout = Layout ?: return Marks;
        if (Running == null && Target != null) {
            for (Lever: Int in 0 until WaterBoardSim.WATER_LEVER) {
                val Slot: Int = Board.SlotLever.indexOf(Lever);
                if (Slot >= 0 && SlotIn[Slot] != Target[Slot]) Marks.add(Mark(Lever, "CLICK", ClickColor.Value));
            }
            if (Marks.isEmpty()) Marks.add(Mark(WaterBoardSim.WATER_LEVER, "CLICK", ClickColor.Value));
        }
        val Now: Int = if (Running == null) 0 else Running.Time + PingTicks();
        val Ordered: List<WaterBoardSolver.Flip> = Remaining.sortedBy {
            Entry: WaterBoardSolver.Flip -> Entry.Tick;
        };
        for (Item: WaterBoardSolver.Flip in Ordered) {
            val Left: Int = Item.Tick - Now;
            if (Running != null && Left <= 0) Marks.add(Mark(Item.Lever, "CLICK", ClickColor.Value));
            else Marks.add(Mark(Item.Lever, "%.1fs".format(Left / TICKS_PER_SECOND), TEXT_COLOR));
        }
        return Marks.distinctBy {
            Item: Mark -> Item.Lever;
        }.take(SHOWN);
    }

    private fun Render(Context: LevelRenderContext) {
        if (!Enabled) return;
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        val Room: RoomFrame = Frame ?: return;
        if (Layout == null) return;
        val Water: BlockPos = Room.ToActual(LEVERS[WaterBoardSim.WATER_LEVER]);
        val Marks: List<Mark> = Marks();
        if (Marks.isEmpty()) {
            if (Job != null) WorldRenderUtil.Text(Context, Vec3.atCenterOf(Water).add(0.0, TEXT_LIFT, 0.0), "Solving...", TEXT_COLOR);
            else if (Failed) WorldRenderUtil.Text(Context, Vec3.atCenterOf(Water).add(0.0, TEXT_LIFT, 0.0), "No solution", TEXT_COLOR);
            return;
        }
        for (Item: Mark in Marks) {
            val Spot: BlockPos = Room.ToActual(LEVERS[Item.Lever]);
            WorldRenderUtil.Text(Context, Vec3.atCenterOf(Spot).add(0.0, TEXT_LIFT, 0.0), Item.Label, Item.Color);
        }
        val First: BlockPos = Room.ToActual(LEVERS[Marks[0].Lever]);
        Highlight(Context, Level, First, ClickColor.Value);
        if (Tracer.Value) WorldRenderUtil.Tracer(Context, Level, First, ClickColor.Value);
        val Second: Mark = Marks.firstOrNull {
            Item: Mark -> Item.Lever != Marks[0].Lever;
        } ?: return;
        val Next: BlockPos = Room.ToActual(LEVERS[Second.Lever]);
        Highlight(Context, Level, Next, NextColor.Value);
        WorldRenderUtil.Path(Context, listOf(WorldRenderUtil.Center(Level, First), WorldRenderUtil.Center(Level, Next)), NextColor.Value);
    }

    private fun Highlight(Context: LevelRenderContext, Level: ClientLevel, Spot: BlockPos, Color: Int) {
        val Shape: VoxelShape = Level.getBlockState(Spot).getShape(Level, Spot);
        if (!Shape.isEmpty) WorldRenderUtil.Box(Context, Shape.bounds().move(Spot).inflate(INFLATE), Color);
    }
}
