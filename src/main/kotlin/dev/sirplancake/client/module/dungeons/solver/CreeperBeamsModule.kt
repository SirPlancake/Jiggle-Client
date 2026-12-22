package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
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
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

object CreeperBeamsModule : Module {
    private const val ROOM_SIZE: Double = 31.0;
    private const val BEAM_COUNT: Int = 5;
    private const val MAX_DISTANCE: Double = 1.5;
    private const val RADIUS: Int = 15;
    private const val FLOOR_Y: Int = 68;
    private const val CEILING_Y: Int = 86;
    private const val SCAN_TICKS: Int = 20;
    private const val INFLATE: Double = 0.002;
    private const val GREY: Int = 0x55808080;
    private const val NO_ROOM: Int = Int.MIN_VALUE;
    private val COLORS: IntArray = intArrayOf(0x55FF4040, 0x5540FF40, 0x554080FF, 0x55FFFF40, 0x55FF40FF);

    override val ID: String = "creeper_beams";
    override val Name: String = "Creeper Beams";
    override val Description: String = "Pairs up the lanterns whose beam runs through the creeper.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override var Enabled: Boolean = false;
    private val Lines: BooleanSetting = BooleanSetting("lines", true);
    private val HideFinished: BooleanSetting = BooleanSetting("hide_finished", false);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(Lines, HideFinished, ThroughWalls);

    private class Beam(val First: BlockPos, val Second: BlockPos, val Distance: Double) {
        fun Shares(Other: Beam): Boolean {
            return First == Other.First || First == Other.Second || Second == Other.First || Second == Other.Second;
        }
    }

    private var Beams: List<Beam> = listOf();
    private var RoomX: Int = NO_ROOM;
    private var RoomZ: Int = NO_ROOM;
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
            Fixed("Lines", SwitchWidget(Lines.Value) {
                Value: Boolean -> Lines.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            Fixed("Hide Finished", SwitchWidget(HideFinished.Value) {
                Value: Boolean -> HideFinished.Value = Value;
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
        val MinX: Int = Dungeon.RoomCorner(Player.x);
        val MinZ: Int = Dungeon.RoomCorner(Player.z);
        if (MinX != RoomX || MinZ != RoomZ) {
            Clear();
            RoomX = MinX;
            RoomZ = MinZ;
        }
        if (Ticks++ % SCAN_TICKS != 0) return;
        val Area: AABB = AABB(MinX.toDouble(), 0.0, MinZ.toDouble(), MinX + ROOM_SIZE, 256.0, MinZ + ROOM_SIZE);
        val Target: Creeper? = Level.getEntitiesOfClass(Creeper::class.java, Area) {
            Each: Creeper -> Each.isAlive;
        }.firstOrNull();
        if (Target == null) {
            Beams = listOf();
            return;
        }
        if (Beams.isEmpty()) Beams = Solve(Level, Target.boundingBox.center);
    }

    private fun Solve(Level: ClientLevel, Center: Vec3): List<Beam> {
        val Origin: BlockPos = BlockPos.containing(Center);
        val Targets: MutableList<BlockPos> = mutableListOf();
        for (Spot: BlockPos in BlockPos.betweenClosed(Origin.x - RADIUS, FLOOR_Y, Origin.z - RADIUS, Origin.x + RADIUS, CEILING_Y, Origin.z + RADIUS)) {
            if (IsTarget(Level, Spot) && Spot != Origin.below()) Targets.add(Spot.immutable());
        }
        val Candidates: MutableList<Beam> = mutableListOf();
        for (First: Int in Targets.indices) {
            for (Second: Int in First + 1 until Targets.size) {
                Candidates.add(Beam(Targets[First], Targets[Second], DistanceToSegment(Center, Vec3.atCenterOf(Targets[First]), Vec3.atCenterOf(Targets[Second]))));
            }
        }
        val Ordered: List<Beam> = Candidates.sortedBy {
            Each: Beam -> Each.Distance;
        };
        val Result: MutableList<Beam> = mutableListOf();
        for (Candidate: Beam in Ordered) {
            if (Result.size >= BEAM_COUNT || Candidate.Distance > MAX_DISTANCE) break;
            val Taken: Boolean = Result.any {
                Each: Beam -> Candidate.Shares(Each);
            };
            if (!Taken) Result.add(Candidate);
        }
        return Result;
    }

    private fun DistanceToSegment(Point: Vec3, Start: Vec3, End: Vec3): Double {
        val Direction: Vec3 = End.subtract(Start);
        val Length: Double = Direction.lengthSqr();
        if (Length == 0.0) return Point.distanceTo(Start);
        val Progress: Double = (Point.subtract(Start).dot(Direction) / Length).coerceIn(0.0, 1.0);
        return Point.distanceTo(Start.add(Direction.scale(Progress)));
    }

    private fun IsTarget(Level: ClientLevel, Spot: BlockPos): Boolean {
        val Found: Block = Level.getBlockState(Spot).block;
        return Found == Blocks.SEA_LANTERN || Found == Blocks.PRISMARINE;
    }

    private fun IsLit(Level: ClientLevel, Spot: BlockPos): Boolean {
        return Level.getBlockState(Spot).`is`(Blocks.PRISMARINE);
    }

    private fun Clear() {
        Beams = listOf();
        RoomX = NO_ROOM;
        RoomZ = NO_ROOM;
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled || Beams.isEmpty()) return;
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        for ((Index: Int, Each: Beam) in Beams.withIndex()) {
            val Done: Boolean = IsLit(Level, Each.First) && IsLit(Level, Each.Second);
            if (Done && HideFinished.Value) continue;
            val Color: Int = if (Done) GREY else COLORS[Index % COLORS.size];
            WorldRenderUtil.Box(Context, AABB(Each.First).inflate(INFLATE), Color, ThroughWalls.Value);
            WorldRenderUtil.Box(Context, AABB(Each.Second).inflate(INFLATE), Color, ThroughWalls.Value);
            if (!Done && Lines.Value) WorldRenderUtil.Path(Context, listOf(Vec3.atCenterOf(Each.First), Vec3.atCenterOf(Each.Second)), Color, ThroughWalls.Value);
        }
    }
}
