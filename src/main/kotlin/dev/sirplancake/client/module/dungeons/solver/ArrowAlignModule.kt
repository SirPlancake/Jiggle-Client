package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

object ArrowAlignModule : Module {
    private const val SPREAD: Double = 3.5;
    private const val TEXT_OUT: Double = 0.6;
    private const val ROTATIONS: Int = 8;
    private const val POINT_RIGHT: Int = 1;
    private const val POINT_DOWN: Int = 3;
    private const val POINT_LEFT: Int = 5;
    private const val POINT_UP: Int = 7;
    private const val START: String = "lime_wool";
    private const val END: String = "red_wool";
    private const val ARROW: String = "arrow";
    private val CENTER: Vec3 = Vec3.atCenterOf(BlockPos(-2, 122, 77));
    private val AREA: DeviceArea = DeviceArea(CENTER);

    override val ID: String = "arrow_align";
    override val Name: String = "Arrow Align";
    override val Description: String = "Shows how many clicks each arrow on the arrow align device needs.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;
    private val TextColor: IntSetting = IntSetting("text_color", 0xFF00FF50.toInt());
    override val Stored: List<Setting<*>> = listOf(TextColor);

    private class Board(val Starts: Set<BlockPos>, val Ends: Set<BlockPos>, val Arrows: Set<BlockPos>, val Right: Direction) {
        fun Matches(Other: Board): Boolean {
            return Starts == Other.Starts && Ends == Other.Ends && Arrows == Other.Arrows;
        }

        fun Around(Spot: BlockPos): List<BlockPos> {
            return listOf(Spot.above(), Spot.below(), Spot.relative(Right), Spot.relative(Right.opposite));
        }
    }

    private class Label(val Spot: Vec3, val Clicks: Int);

    private var Labels: List<Label> = listOf();
    private var Solved: Board? = null;
    private var Route: Map<BlockPos, BlockPos> = mapOf();

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to listOf(SettingRows.Color("Text Color", TextColor)));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        Labels = if (Enabled && Level != null && AREA.IsNear()) Find(Level) else listOf();
    }

    private fun Find(Level: ClientLevel): List<Label> {
        val Frames: Map<BlockPos, ItemFrame> = Level.getEntitiesOfClass(ItemFrame::class.java, AABB(CENTER, CENTER).inflate(SPREAD)).associateBy(ItemFrame::getPos);
        val Kinds: Map<BlockPos, String> = Frames.mapValues {
            (_: BlockPos, Frame: ItemFrame) -> BuiltInRegistries.ITEM.getKey(Frame.item.item).path;
        };
        val Facing: Direction = Frames.values.firstOrNull()?.direction ?: return listOf();
        val Current: Board = Board(All(Kinds, START), All(Kinds, END), All(Kinds, ARROW), Facing.counterClockWise);
        if (Solved?.Matches(Current) != true) {
            Solved = Current;
            Route = Solve(Current);
        }
        return Route.mapNotNull {
            (Spot: BlockPos, Next: BlockPos) -> LabelOf(Frames[Spot] ?: return@mapNotNull null, Spot, Next, Facing);
        };
    }

    private fun All(Kinds: Map<BlockPos, String>, Wanted: String): Set<BlockPos> {
        return Kinds.filterValues {
            Kind: String -> Kind == Wanted;
        }.keys;
    }

    private fun LabelOf(Frame: ItemFrame, Spot: BlockPos, Next: BlockPos, Facing: Direction): Label? {
        val Wanted: Int = when (Next) {
            Spot.above() -> POINT_UP;
            Spot.below() -> POINT_DOWN;
            Spot.relative(Facing.counterClockWise) -> POINT_RIGHT;
            else -> POINT_LEFT;
        };
        val Clicks: Int = Math.floorMod(Wanted - Frame.rotation, ROTATIONS);
        if (Clicks == 0) return null;
        return Label(Vec3.atCenterOf(Spot).add(Facing.stepX * TEXT_OUT, 0.0, Facing.stepZ * TEXT_OUT), Clicks);
    }

    private fun Solve(Target: Board): Map<BlockPos, BlockPos> {
        val Steps: Map<BlockPos, Int> = StepsToEnd(Target);
        val Found: MutableMap<BlockPos, BlockPos> = mutableMapOf();
        for (First: BlockPos in Target.Starts.flatMap(Target::Around)) {
            var Here: BlockPos = First;
            while (Here in Target.Arrows && Here in Steps && Here !in Found) {
                val Next: BlockPos = Target.Around(Here).minByOrNull {
                    Spot: BlockPos -> Steps[Spot] ?: Int.MAX_VALUE;
                } ?: break;
                Found[Here] = Next;
                Here = Next;
            }
        }
        return Found;
    }

    private fun StepsToEnd(Target: Board): Map<BlockPos, Int> {
        val Steps: MutableMap<BlockPos, Int> = mutableMapOf();
        var Edge: Set<BlockPos> = Target.Ends;
        var Distance: Int = 0;
        while (Edge.isNotEmpty()) {
            for (Spot: BlockPos in Edge) Steps[Spot] = Distance;
            Distance++;
            Edge = Edge.flatMap(Target::Around).filter {
                Spot: BlockPos -> Spot in Target.Arrows && Spot !in Steps;
            }.toSet();
        }
        return Steps;
    }

    private fun Render(Context: WorldContext) {
        for (Item: Label in Labels) WorldRenderUtil.Text(Context, Item.Spot, Item.Clicks.toString(), TextColor.Value);
    }
}
