package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import kotlin.math.abs;

object IceFillModule : Module {
    private const val ROOM_SIZE: Int = 31;
    private const val MIN_Y: Int = 68;
    private const val MAX_Y: Int = 73;
    private const val MIN_BOARD: Int = 4;
    private const val BOARDS: Int = 3;
    private const val SCAN_TICKS: Int = 20;
    private const val LINE_LIFT: Double = 0.05;
    private const val HALF: Double = 0.5;
    private const val NO_ROOM: Int = Int.MIN_VALUE;

    override val ID: String = "ice_fill";
    override val Name: String = "Ice Fill";
    override val Description: String = "Draws a path over each Ice Fill board that crosses every ice block once.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val PathColor: IntSetting = IntSetting("path_color", 0xFF00FF50.toInt());
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(PathColor, ThroughWalls);
    private var RoomX: Int = NO_ROOM;
    private var RoomZ: Int = NO_ROOM;
    private var Paths: List<List<Vec3>> = listOf();
    private var Ice: Set<BlockPos> = setOf();
    private var Ticks: Int = 0;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Path" to listOf(
            Fixed("Path Color", ColorWidget(PathColor.Value) {
                Value: Int -> PathColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger()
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
        if (MinX != RoomX || MinZ != RoomZ) {
            Reset();
            RoomX = MinX;
            RoomZ = MinZ;
        }
        if (IsSolved() || Ticks++ % SCAN_TICKS != 0) return;
        Update(Level, MinX, MinZ);
    }

    private fun Update(Level: ClientLevel, MinX: Int, MinZ: Int) {
        if (!RoomChunks.AreLoaded(Level, MinX, MinZ)) return;
        val Found: Set<BlockPos> = Scan(Level, MinX, MinZ);
        if (Found == Ice) return;
        Ice = Found;
        Paths = Build(Found, MinX, MinZ);
    }

    private fun IsSolved(): Boolean {
        return Paths.size >= BOARDS && Paths.none {
            Path: List<Vec3> -> Path.isEmpty();
        };
    }

    private fun Build(Cells: Set<BlockPos>, MinX: Int, MinZ: Int): List<List<Vec3>> {
        val Boards: List<Set<BlockPos>> = Group(Cells).filter {
            Board: Set<BlockPos> -> Board.size >= MIN_BOARD;
        }.sortedBy {
            Board: Set<BlockPos> -> Board.first().y;
        }.take(BOARDS);
        if (Boards.size < 2) return listOf();
        val Middle: Vec3 = Vec3(MinX + ROOM_SIZE / 2.0 - HALF, 0.0, MinZ + ROOM_SIZE / 2.0 - HALF);
        val Result: MutableList<List<Vec3>> = mutableListOf();
        for (Index: Int in Boards.indices) {
            val Ahead: Direction = if (Index + 1 < Boards.size) Heading(Boards[Index], Boards[Index + 1]) else Heading(Boards[Index - 1], Boards[Index]);
            val Path: List<Vec3> = SolveBoard(Boards[Index], Ahead, Middle);
            if (Path.isEmpty()) JiggleClient.LOGGER.info("Ice Fill: no path for board {}", Index + 1);
            Result.add(Path);
        }
        return Result;
    }

    private fun Scan(Level: ClientLevel, MinX: Int, MinZ: Int): Set<BlockPos> {
        val Cells: MutableSet<BlockPos> = HashSet();
        for (X: Int in MinX until MinX + ROOM_SIZE) {
            for (Z: Int in MinZ until MinZ + ROOM_SIZE) {
                for (Y: Int in MIN_Y..MAX_Y) {
                    val Spot: BlockPos = BlockPos(X, Y, Z);
                    val Below: BlockState = Level.getBlockState(Spot.below());
                    if (Level.getBlockState(Spot).isAir && (Below.`is`(Blocks.ICE) || Below.`is`(Blocks.PACKED_ICE))) Cells.add(Spot);
                }
            }
        }
        return Cells;
    }

    private fun Group(Cells: Set<BlockPos>): List<Set<BlockPos>> {
        val Left: MutableSet<BlockPos> = HashSet(Cells);
        val Groups: MutableList<Set<BlockPos>> = mutableListOf();
        while (Left.isNotEmpty()) {
            val Seed: BlockPos = Left.first();
            val Board: MutableSet<BlockPos> = mutableSetOf(Seed);
            val Queue: ArrayDeque<BlockPos> = ArrayDeque(listOf(Seed));
            Left.remove(Seed);
            while (Queue.isNotEmpty()) {
                val Cell: BlockPos = Queue.removeFirst();
                for (Side: Direction in Direction.Plane.HORIZONTAL) {
                    val Next: BlockPos = Cell.relative(Side);
                    if (!Left.remove(Next)) continue;
                    Board.add(Next);
                    Queue.addLast(Next);
                }
            }
            Groups.add(Board);
        }
        return Groups;
    }

    private fun Heading(From: Set<BlockPos>, To: Set<BlockPos>): Direction {
        val Start: Vec3 = Centroid(From);
        val End: Vec3 = Centroid(To);
        return Direction.getApproximateNearest(End.x - Start.x, 0.0, End.z - Start.z);
    }

    private fun Centroid(Board: Set<BlockPos>): Vec3 {
        var X: Double = 0.0;
        var Z: Double = 0.0;
        for (Cell: BlockPos in Board) {
            X += Cell.x;
            Z += Cell.z;
        }
        return Vec3(X / Board.size, 0.0, Z / Board.size);
    }

    private fun SolveBoard(Board: Set<BlockPos>, Ahead: Direction, Middle: Vec3): List<Vec3> {
        val Start: BlockPos = Extreme(Board, Ahead.opposite, Middle);
        val End: BlockPos = Extreme(Board, Ahead, Middle);
        var MinX: Int = Int.MAX_VALUE;
        var MinZ: Int = Int.MAX_VALUE;
        var MaxX: Int = Int.MIN_VALUE;
        var MaxZ: Int = Int.MIN_VALUE;
        for (Cell: BlockPos in Board) {
            MinX = minOf(MinX, Cell.x);
            MinZ = minOf(MinZ, Cell.z);
            MaxX = maxOf(MaxX, Cell.x);
            MaxZ = maxOf(MaxZ, Cell.z);
        }
        val Open: Array<BooleanArray> = Array(MaxX - MinX + 1) {
            _: Int -> BooleanArray(MaxZ - MinZ + 1);
        };
        for (Cell: BlockPos in Board) Open[Cell.x - MinX][Cell.z - MinZ] = true;
        val Y: Int = Start.y;
        return IceFillSolver.Solve(Open, intArrayOf(Start.x - MinX, Start.z - MinZ), intArrayOf(End.x - MinX, End.z - MinZ)).map {
            Cell: IntArray -> Vec3(MinX + Cell[0] + HALF, Y + LINE_LIFT, MinZ + Cell[1] + HALF);
        };
    }

    private fun Extreme(Board: Set<BlockPos>, Toward: Direction, Middle: Vec3): BlockPos {
        var Best: BlockPos = Board.first();
        var BestReach: Int = Int.MIN_VALUE;
        var BestOffset: Double = Double.MAX_VALUE;
        for (Cell: BlockPos in Board) {
            val Reach: Int = Cell.x * Toward.stepX + Cell.z * Toward.stepZ;
            val Offset: Double = abs((Cell.x - Middle.x) * Toward.stepZ - (Cell.z - Middle.z) * Toward.stepX);
            if (Offset < BestOffset || (Offset == BestOffset && Reach > BestReach)) {
                Best = Cell;
                BestReach = Reach;
                BestOffset = Offset;
            }
        }
        return Best;
    }

    private fun Reset() {
        RoomX = NO_ROOM;
        RoomZ = NO_ROOM;
        Paths = listOf();
        Ice = setOf();
        Ticks = 0;
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled) return;
        for (Path: List<Vec3> in Paths) WorldRenderUtil.Path(Context, Path, PathColor.Value, ThroughWalls.Value);
    }
}
