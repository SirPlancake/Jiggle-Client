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
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.map.CurrentRoom;
import dev.sirplancake.client.util.hypixel.map.RoomInfo;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

object IcePathModule : Module {
    private const val ROOM: String = "Ice Path";
    private const val SIZE: Int = 19;
    private const val ORIGIN: Int = 8;
    private const val BOARD_Y: Int = 67;
    private const val GOAL_X: Int = 7;
    private const val GOAL_Z: Int = SIZE - 1;
    private const val ROOM_SIZE: Int = 31;
    private const val ROOM_HALF: Int = 15;
    private const val TURNS: Int = 4;
    private const val NO_TURN: Int = -1;
    private const val NO_CELL: Int = -1;
    private const val NO_ROOM: Int = Int.MIN_VALUE;
    private const val SEARCH_BELOW: Double = 3.0;
    private const val SEARCH_ABOVE: Double = 3.0;
    private const val LINE_LIFT: Double = 0.1;
    private const val HALF: Double = 0.5;

    override val ID: String = "ice_path";
    override val Name: String = "Ice Path";
    override val Description: String = "Highlights the Ice Path silverfish and draws the way to the exit.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val HighlightColor: IntSetting = IntSetting("highlight_color", 0x3300FF50);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(HighlightColor, Tracer, ThroughWalls);
    private var Fish: Silverfish? = null;
    private var RoomX: Int = NO_ROOM;
    private var RoomZ: Int = NO_ROOM;
    private var Turn: Int = NO_TURN;
    private var FishCell: Int = NO_CELL;
    private var Path: List<Vec3> = listOf();

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to listOf(
            Fixed("Highlight Color", ColorWidget(HighlightColor.Value) {
                Value: Int -> HighlightColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Tracer", SwitchWidget(Tracer.Value) {
                Value: Boolean -> Tracer.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger()
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Player: LocalPlayer? = Game.player;
        val Ready: Boolean = Enabled && Level != null && Player != null && HypixelUtil.IsDungeon() && InPuzzle(Level, Player);
        if (!Ready) Clear();
        val Found: Silverfish? = if (Ready) FindFish(Level, Player) else null;
        if (Found !== Fish) Fish?.let(EntityHighlightUtil::Remove);
        Fish = Found;
        if (Found == null || Level == null) {
            FishCell = NO_CELL;
            Path = listOf();
            return;
        }
        EntityHighlightUtil.Set(Found, HighlightColor.Value, ThroughWalls.Value);
        Track(Level, Found);
    }

    private fun InPuzzle(Level: ClientLevel, Player: LocalPlayer): Boolean {
        val Here: Int = CurrentRoom.CellOf(Player);
        if (Here == CurrentRoom.OUTSIDE) return false;
        val Info: RoomInfo? = CurrentRoom.InfoAt(Level, Here);
        return Info == null || Info.Name == ROOM;
    }

    private fun Enter(Level: ClientLevel, MinX: Int, MinZ: Int) {
        if (MinX == RoomX && MinZ == RoomZ) return;
        Clear();
        RoomX = MinX;
        RoomZ = MinZ;
        Turn = PickTurn(Level);
    }

    private fun Track(Level: ClientLevel, Found: Silverfish) {
        val Cell: Int = CellOf(Found.blockPosition());
        if (Cell == NO_CELL || Cell == FishCell) return;
        FishCell = Cell;
        Path = IcePathSolver.Solve(Read(Level), Cell, GOAL_X * SIZE + GOAL_Z).map {
            Step: Int -> Point(Step);
        };
    }

    private fun PickTurn(Level: ClientLevel): Int {
        var Best: Int = 0;
        var BestScore: Int = Int.MIN_VALUE;
        for (Candidate: Int in 0 until TURNS) {
            var Score: Int = 0;
            for (Index: Int in 0 until SIZE) {
                for (Edge: Int in intArrayOf(0, SIZE - 1)) {
                    if (!Level.getBlockState(Cell(Candidate, Index, Edge)).isAir) Score++;
                    if (!Level.getBlockState(Cell(Candidate, Edge, Index)).isAir) Score++;
                }
            }
            if (!Level.getBlockState(Cell(Candidate, GOAL_X, GOAL_Z)).isAir) Score -= SIZE;
            if (Score > BestScore) {
                Best = Candidate;
                BestScore = Score;
            }
        }
        JiggleClient.LOGGER.info("Ice Path: picked turn {} with border score {}", Best, BestScore);
        return Best;
    }

    private fun Read(Level: ClientLevel): Array<BooleanArray> {
        return Array(SIZE) {
            X: Int -> BooleanArray(SIZE) {
                Z: Int -> !Level.getBlockState(Cell(Turn, X, Z)).isAir;
            };
        };
    }

    private fun CellOf(Spot: BlockPos): Int {
        for (X: Int in 0 until SIZE) {
            for (Z: Int in 0 until SIZE) {
                val Candidate: BlockPos = Cell(Turn, X, Z);
                if (Candidate.x == Spot.x && Candidate.z == Spot.z) return X * SIZE + Z;
            }
        }
        return NO_CELL;
    }

    private fun Cell(Rotation: Int, X: Int, Z: Int): BlockPos {
        val OffsetX: Int = X - ORIGIN;
        val OffsetZ: Int = Z - ORIGIN;
        val CenterX: Int = RoomX + ROOM_HALF;
        val CenterZ: Int = RoomZ + ROOM_HALF;
        return when (Rotation) {
            0 -> BlockPos(CenterX + OffsetX, BOARD_Y, CenterZ + OffsetZ);
            1 -> BlockPos(CenterX + OffsetZ, BOARD_Y, CenterZ - OffsetX);
            2 -> BlockPos(CenterX - OffsetX, BOARD_Y, CenterZ - OffsetZ);
            else -> BlockPos(CenterX - OffsetZ, BOARD_Y, CenterZ + OffsetX);
        };
    }

    private fun Point(Index: Int): Vec3 {
        val Spot: BlockPos = Cell(Turn, Index / SIZE, Index % SIZE);
        return Vec3(Spot.x + HALF, Spot.y + LINE_LIFT, Spot.z + HALF);
    }

    private fun Clear() {
        RoomX = NO_ROOM;
        RoomZ = NO_ROOM;
        Turn = NO_TURN;
        FishCell = NO_CELL;
        Path = listOf();
    }

    private fun FindFish(Level: ClientLevel, Player: LocalPlayer): Silverfish? {
        val MinX: Int = Dungeon.RoomCorner(Player.x);
        val MinZ: Int = Dungeon.RoomCorner(Player.z);
        val Area: AABB = AABB(MinX.toDouble(), BOARD_Y - SEARCH_BELOW, MinZ.toDouble(), (MinX + ROOM_SIZE).toDouble(), BOARD_Y + SEARCH_ABOVE, (MinZ + ROOM_SIZE).toDouble());
        val Nearby: List<Silverfish> = Level.getEntitiesOfClass(Silverfish::class.java, Area) {
            Candidate: Silverfish -> Candidate.isAlive;
        };
        if (Nearby.isEmpty()) {
            Clear();
            return null;
        }
        Enter(Level, MinX, MinZ);
        val OnBoard: List<Silverfish> = Nearby.filter {
            Candidate: Silverfish -> CellOf(Candidate.blockPosition()) != NO_CELL;
        };
        return OnBoard.firstOrNull {
            Candidate: Silverfish -> Candidate === Fish;
        } ?: OnBoard.firstOrNull();
    }

    private fun Render(Context: WorldContext) {
        val Target: Silverfish = Fish ?: return;
        if (!Enabled) return;
        WorldRenderUtil.Path(Context, Path, HighlightColor.Value, ThroughWalls.Value);
        if (Tracer.Value) WorldRenderUtil.Tracer(Context, Target, HighlightColor.Value, ThroughWalls.Value);
    }
}
