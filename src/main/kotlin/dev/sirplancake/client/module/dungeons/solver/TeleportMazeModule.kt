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
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import kotlin.math.abs;
import kotlin.math.acos;
import kotlin.math.cos;
import kotlin.math.floor;
import kotlin.math.sin;
import kotlin.math.sqrt;

object TeleportMazeModule : Module {
    private const val ROOM_SIZE: Int = 31;
    private const val PAD_Y: Int = 69;
    private const val CELL: Int = 8;
    private const val GRID: Int = 3;
    private const val MIDDLE: Int = 1;
    private const val MIN_PADS: Int = 20;
    private const val SCAN_TICKS: Int = 20;
    private const val JUMP: Double = 2.5;
    private const val NEAR: Double = 3.0;
    private const val LANDING_Y: Double = 69.5;
    private const val LANDING_SLACK: Double = 0.1;
    private const val INFLATE: Double = 0.002;
    private const val NO_ROOM: Int = Int.MIN_VALUE;

    override val ID: String = "teleport_maze";
    override val Name: String = "Teleport Maze";
    override val Description: String = "Works out which pad leads to the end from where each teleport points you.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val RightColor: IntSetting = IntSetting("right_color", 0x5500FF50);
    private val WrongColor: IntSetting = IntSetting("wrong_color", 0x55FF4040);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(RightColor, WrongColor, Tracer, ThroughWalls);

    private class Pad(val Spot: BlockPos, val CellX: Int, val CellZ: Int) {
        var Used: Boolean = false;
        var Error: Double = 0.0;
    }

    private var Pads: List<Pad> = listOf();
    private var Special: Set<Pad> = setOf();
    private var Hints: Int = 0;
    private var Next: Pad? = null;
    private var MinX: Int = 0;
    private var MinZ: Int = 0;
    private var RoomX: Int = NO_ROOM;
    private var RoomZ: Int = NO_ROOM;
    private var Last: Vec3? = null;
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
            Fixed("Right Pad Color", ColorWidget(RightColor.Value) {
                Value: Int -> RightColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Used Pad Color", ColorWidget(WrongColor.Value) {
                Value: Int -> WrongColor.Value = Value;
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
            Clear();
            return;
        }
        val CornerX: Int = Dungeon.RoomCorner(Player.x);
        val CornerZ: Int = Dungeon.RoomCorner(Player.z);
        if (CornerX != RoomX || CornerZ != RoomZ) {
            Clear();
            RoomX = CornerX;
            RoomZ = CornerZ;
        }
        if (Pads.isEmpty()) {
            if (Ticks++ % SCAN_TICKS == 0) Scan(Level, CornerX, CornerZ);
            return;
        }
        val Now: Vec3 = Player.position();
        val Before: Vec3? = Last;
        Last = Now;
        if (Before != null && Before.distanceTo(Now) > JUMP && abs(Now.y - LANDING_Y) < LANDING_SLACK) Teleported(Before, Now, Player.yRot);
        Next = PadsIn(Now)?.filter {
            Item: Pad -> !Item.Used;
        }?.minByOrNull {
            Item: Pad -> Item.Error;
        }?.takeIf {
            Item: Pad -> Hints > 0 && Item !in Special;
        };
    }

    private fun Scan(Level: ClientLevel, CornerX: Int, CornerZ: Int) {
        val Spots: MutableList<BlockPos> = mutableListOf();
        for (X: Int in CornerX until CornerX + ROOM_SIZE) {
            for (Z: Int in CornerZ until CornerZ + ROOM_SIZE) {
                val Spot: BlockPos = BlockPos(X, PAD_Y, Z);
                if (Level.getBlockState(Spot).`is`(Blocks.END_PORTAL_FRAME)) Spots.add(Spot);
            }
        }
        if (Spots.size < MIN_PADS) return;
        MinX = Spots.minOf {
            Spot: BlockPos -> Spot.x;
        };
        MinZ = Spots.minOf {
            Spot: BlockPos -> Spot.z;
        };
        Pads = Spots.map {
            Spot: BlockPos -> Pad(Spot, (Spot.x - MinX) / CELL, (Spot.z - MinZ) / CELL);
        };
        Special = Pads.filter {
            Item: Pad -> (Item.CellX == MIDDLE && Item.CellZ == MIDDLE) || CellSize(Item) == 1;
        }.toSet();
    }

    private fun CellSize(Target: Pad): Int {
        return Pads.count {
            Other: Pad -> Other.CellX == Target.CellX && Other.CellZ == Target.CellZ;
        };
    }

    private fun Teleported(From: Vec3, To: Vec3, Yaw: Float) {
        val Left: Pad = NearPad(From) ?: return;
        val Landed: Pad = NearPad(To) ?: return;
        if (Landed in Special) return;
        Left.Used = Left !in Special;
        Landed.Used = true;
        val Radians: Double = Math.toRadians(Yaw.toDouble());
        val LookX: Double = -sin(Radians);
        val LookZ: Double = cos(Radians);
        for (Item: Pad in Pads) {
            if (Item.Used || Item in Special) continue;
            val OffsetX: Double = Item.Spot.x + 0.5 - To.x;
            val OffsetZ: Double = Item.Spot.z + 0.5 - To.z;
            val Length: Double = sqrt(OffsetX * OffsetX + OffsetZ * OffsetZ);
            if (Length == 0.0) continue;
            Item.Error += Math.toDegrees(acos(((LookX * OffsetX + LookZ * OffsetZ) / Length).coerceIn(-1.0, 1.0)));
        }
        Hints++;
    }

    private fun PadsIn(Point: Vec3): List<Pad>? {
        val CellX: Int = Math.floorDiv(floor(Point.x).toInt() - MinX, CELL);
        val CellZ: Int = Math.floorDiv(floor(Point.z).toInt() - MinZ, CELL);
        if (CellX !in 0 until GRID || CellZ !in 0 until GRID) return null;
        return Pads.filter {
            Item: Pad -> Item.CellX == CellX && Item.CellZ == CellZ;
        };
    }

    private fun NearPad(Point: Vec3): Pad? {
        return PadsIn(Point)?.firstOrNull {
            Item: Pad -> abs(Point.x - (Item.Spot.x + 0.5)) + abs(Point.z - (Item.Spot.z + 0.5)) <= NEAR;
        };
    }

    private fun Clear() {
        Pads = listOf();
        Special = setOf();
        Hints = 0;
        Next = null;
        Last = null;
        RoomX = NO_ROOM;
        RoomZ = NO_ROOM;
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled || Pads.isEmpty()) return;
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        for (Item: Pad in Pads) {
            if (Item.Used) WorldRenderUtil.Box(Context, AABB(Item.Spot).inflate(INFLATE), WrongColor.Value, ThroughWalls.Value);
        }
        val Target: Pad = Next ?: return;
        WorldRenderUtil.Box(Context, AABB(Target.Spot).inflate(INFLATE), RightColor.Value, ThroughWalls.Value);
        if (Tracer.Value) WorldRenderUtil.BlockTracer(Context, Level, Target.Spot, RightColor.Value, ThroughWalls.Value);
    }
}
