package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.RoomFrame;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.shapes.VoxelShape;

object BoulderModule : Module {
    private const val BASE_Y: Int = 65;
    private const val FIRST: Int = 24;
    private const val SPACING: Int = 3;
    private const val MIN_BOULDERS: Int = 8;
    private const val SCAN_TICKS: Int = 10;
    private const val NO_BOARD: Long = -1L;
    private const val INFLATE: Double = 0.002;

    override val ID: String = "boulder";
    override val Name: String = "Boulder";
    override val Description: String = "Highlights the button for the next boulder to push.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val HighlightColor: IntSetting = IntSetting("highlight_color", 0x3300FF50);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(HighlightColor, Tracer, ThroughWalls);
    private var Frame: RoomFrame? = null;
    private var Board: Long = NO_BOARD;
    private var Button: BlockPos? = null;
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
        val Position: Long = BoulderSolver.Position(Read(Level, Known), Standing(Player.blockPosition(), Known));
        if (Position == Board) return;
        Board = Position;
        Button = BoulderSolver.FirstPush(Position)?.let {
            Push: BoulderSolver.Move -> FindButton(Level, Known, Push);
        };
    }

    private fun Find(Level: ClientLevel, MinX: Int, MinZ: Int): RoomFrame? {
        val Door: RoomFrame.Rotation = RoomFrame.Entrance(Level, MinX, MinZ) ?: return null;
        val Candidate: RoomFrame = RoomFrame(MinX, MinZ, Door);
        return if (java.lang.Long.bitCount(Read(Level, Candidate)) >= MIN_BOULDERS) Candidate else null;
    }

    private fun Read(Level: ClientLevel, Room: RoomFrame): Long {
        var Boulders: Long = 0;
        for (Index: Int in 0 until BoulderSolver.CELLS) {
            val Found: Block = Level.getBlockState(Room.ToActual(Cell(Index))).block;
            if (Found == Blocks.BIRCH_PLANKS || Found == Blocks.JUNGLE_PLANKS) Boulders = Boulders or (1L shl Index);
        }
        return Boulders;
    }

    private fun Standing(Feet: BlockPos, Room: RoomFrame): Int {
        return (0 until BoulderSolver.CELLS).firstOrNull {
            Index: Int -> Room.ToActual(Cell(Index)).atY(Feet.y).distChessboard(Feet) <= 1;
        } ?: BoulderSolver.ENTRANCE;
    }

    private fun FindButton(Level: ClientLevel, Room: RoomFrame, Push: BoulderSolver.Move): BlockPos? {
        val Start: BlockPos = Room.ToActual(Cell(Push.From));
        val End: BlockPos = Room.ToActual(Cell(Push.Rock));
        val StepX: Int = Integer.signum(End.x - Start.x);
        val StepZ: Int = Integer.signum(End.z - Start.z);
        for (Distance: Int in 1 until SPACING) {
            for (Y: Int in BASE_Y..BASE_Y + 1) {
                val Candidate: BlockPos = BlockPos(Start.x + StepX * Distance, Y, Start.z + StepZ * Distance);
                if (Level.getBlockState(Candidate).`is`(Blocks.STONE_BUTTON)) return Candidate;
            }
        }
        return null;
    }

    private fun Cell(Index: Int): BlockPos {
        return BlockPos(FIRST - SPACING * (Index % BoulderSolver.COLUMNS), BASE_Y, FIRST - SPACING * (Index / BoulderSolver.COLUMNS));
    }

    private fun Reset() {
        Frame = null;
        Board = NO_BOARD;
        Button = null;
    }

    private fun Render(Context: WorldContext) {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        val Spot: BlockPos = Button ?: return;
        if (!Enabled) return;
        val Shape: VoxelShape = Level.getBlockState(Spot).getShape(Level, Spot);
        if (!Shape.isEmpty) WorldRenderUtil.Box(Context, Shape.bounds().move(Spot).inflate(INFLATE), HighlightColor.Value, ThroughWalls.Value);
        if (Tracer.Value) WorldRenderUtil.BlockTracer(Context, Level, Spot, HighlightColor.Value, ThroughWalls.Value);
    }
}
