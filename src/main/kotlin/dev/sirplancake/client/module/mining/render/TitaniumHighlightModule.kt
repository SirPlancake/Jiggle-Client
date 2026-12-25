package dev.sirplancake.client.module.mining.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.SightUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.SkyBlock;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

object TitaniumHighlightModule : Module {
    private const val SCAN_TICKS: Int = 10;
    private const val SHORTEST_RANGE: Int = 8;
    private const val LONGEST_RANGE: Int = 64;
    private const val SECTION_SIZE: Int = 16;
    private const val SECTION_SHIFT: Int = 4;
    private const val SIGHT_TICKS: Int = 4;
    private val ISLANDS: Set<String> = setOf("Dwarven Mines", "Mineshaft");

    override val ID: String = "titanium_highlight";
    override val Name: String = "Titanium ESP";
    override val Description: String = "Highlights titanium in the Dwarven Mines, the Glacite Tunnels and Mineshafts.";
    override val Category: Int = Module.MINING;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val Color: IntSetting = IntSetting("color", 0x3300FF50);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    private val Range: IntSetting = IntSetting("range", 32);
    override val Stored: List<Setting<*>> = listOf(Color, Tracer, ThroughWalls, Range);

    private var Spots: List<BlockPos> = listOf();
    private var Traced: List<BlockPos> = listOf();
    private var LastLevel: ClientLevel? = null;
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
            SettingRows.Color("Color", Color),
            SettingRows.Toggle("Tracer", Tracer),
            SettingRows.Toggle("Through Walls", ThroughWalls),
            SettingRows.Slider("Render Distance", Range, SHORTEST_RANGE, LONGEST_RANGE)
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Self: LocalPlayer? = Game.player;
        if (Level !== LastLevel) Clear();
        LastLevel = Level;
        if (!Enabled || Level == null || Self == null) {
            Clear();
            return;
        }
        if (Ticks % SCAN_TICKS == 0) Spots = if (SkyBlock.GetIsland() in ISLANDS) Find(Level, Self.eyePosition) else listOf();
        Spots = Spots.filter {
            Spot: BlockPos -> IsTitanium(Level.getBlockState(Spot));
        };
        if (Ticks++ % SIGHT_TICKS == 0) Traced = Spots.filter {
            Spot: BlockPos -> ThroughWalls.Value || SightUtil.CanSee(Spot, WorldRenderUtil.Center(Level, Spot));
        };
        Traced = Traced.filter(Spots.toSet()::contains);
    }

    private fun Clear() {
        Spots = listOf();
        Traced = listOf();
        Ticks = 0;
    }

    private fun Find(Level: ClientLevel, Eye: Vec3): List<BlockPos> {
        val Reach: Int = Range.Value.coerceIn(SHORTEST_RANGE, LONGEST_RANGE);
        val Middle: BlockPos = BlockPos.containing(Eye);
        val Found: MutableList<BlockPos> = mutableListOf();
        for (ChunkX: Int in (Middle.x - Reach shr SECTION_SHIFT)..(Middle.x + Reach shr SECTION_SHIFT)) {
            for (ChunkZ: Int in (Middle.z - Reach shr SECTION_SHIFT)..(Middle.z + Reach shr SECTION_SHIFT)) {
                if (!Level.hasChunk(ChunkX, ChunkZ)) continue;
                val Chunk: LevelChunk = Level.getChunk(ChunkX, ChunkZ);
                for (Index: Int in Chunk.sections.indices) {
                    val Bottom: Int = Chunk.getSectionYFromSectionIndex(Index) shl SECTION_SHIFT;
                    if (Bottom > Middle.y + Reach || Bottom + SECTION_SIZE <= Middle.y - Reach) continue;
                    FindIn(Chunk.sections[Index], BlockPos(ChunkX shl SECTION_SHIFT, Bottom, ChunkZ shl SECTION_SHIFT), Found);
                }
            }
        }
        return Found.filter {
            Spot: BlockPos -> Spot.distToCenterSqr(Eye) <= Reach.toDouble() * Reach;
        };
    }

    private fun FindIn(Section: LevelChunkSection, Corner: BlockPos, Found: MutableList<BlockPos>) {
        if (Section.hasOnlyAir() || !Section.maybeHas(::IsTitanium)) return;
        for (Y: Int in 0 until SECTION_SIZE) {
            for (Z: Int in 0 until SECTION_SIZE) {
                for (X: Int in 0 until SECTION_SIZE) {
                    if (IsTitanium(Section.getBlockState(X, Y, Z))) Found.add(Corner.offset(X, Y, Z));
                }
            }
        }
    }

    private fun IsTitanium(State: BlockState): Boolean {
        return State.`is`(Blocks.POLISHED_DIORITE);
    }

    private fun Render(Context: WorldContext) {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        if (!Enabled || Level !== LastLevel) return;
        for (Spot: BlockPos in Spots) WorldRenderUtil.BlockBox(Context, Level, Spot, Color.Value, ThroughWalls.Value);
        if (!Tracer.Value) return;
        for (Spot: BlockPos in Traced) WorldRenderUtil.PointTracer(Context, WorldRenderUtil.Center(Level, Spot), Color.Value, ThroughWalls.Value);
    }
}
