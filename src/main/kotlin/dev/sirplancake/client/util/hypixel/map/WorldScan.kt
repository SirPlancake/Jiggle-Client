package dev.sirplancake.client.util.hypixel.map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.IdentityHashMap;

object WorldScan {
    private const val CENTER: Int = -185;
    private const val CELL: Int = 32;
    private const val CORE_TOP: Int = 140;
    private const val CORE_BOTTOM: Int = 12;
    private const val ROOF_TOP: Int = 255;
    private const val DOOR_Y: Int = 69;
    private const val WALL_REACH: Int = 11;
    private const val HASH_STEP: Int = 31;
    private const val CHUNK_SHIFT: Int = 4;
    private const val AIR: String = "minecraft:air";
    private const val PLANKS: String = "_planks";
    private val DOOR_ROOFS: Set<Int> = setOf(73, 74, 81, 82);
    private val IGNORED: Set<String> = setOf(
        "minecraft:chest", "minecraft:trapped_chest", "minecraft:piston_head", "minecraft:moving_piston",
        "minecraft:water", "minecraft:lava", "minecraft:fire", "minecraft:soul_fire"
    );
    private val TOKENS: IdentityHashMap<Block, Int> = IdentityHashMap();

    fun FindRoom(World: Level, Cell: Int): RoomInfo? {
        val X: Int = CenterOf(Cell % DungeonMap.SIZE);
        val Z: Int = CenterOf(Cell / DungeonMap.SIZE);
        if (!Loaded(World, X, Z)) return null;
        return RoomList.Find(Core(World, X, Z));
    }

    fun HasRoom(World: Level, Cell: Int): Boolean {
        val X: Int = CenterOf(Cell % DungeonMap.SIZE);
        val Z: Int = CenterOf(Cell / DungeonMap.SIZE);
        return Filled(World, X, Z) && listOf(-WALL_REACH, WALL_REACH).all {
            Step: Int -> Filled(World, X + Step, Z) && Filled(World, X, Z + Step);
        };
    }

    fun IsMerged(World: Level, Target: Door): Boolean {
        val Gap: BlockPos = DoorSpot(Target);
        return listOf(-WALL_REACH, WALL_REACH).all {
            Step: Int -> if (Target.Sideways()) Filled(World, Gap.x, Gap.z + Step) else Filled(World, Gap.x + Step, Gap.z);
        };
    }

    private fun Filled(World: Level, X: Int, Z: Int): Boolean {
        return Loaded(World, X, Z) && Roof(World, X, Z) > 0;
    }

    fun DoorSpot(Target: Door): BlockPos {
        val X: Int = (CenterOf(Target.First % DungeonMap.SIZE) + CenterOf(Target.Second % DungeonMap.SIZE)) / 2;
        val Z: Int = (CenterOf(Target.First / DungeonMap.SIZE) + CenterOf(Target.Second / DungeonMap.SIZE)) / 2;
        return BlockPos(X, DOOR_Y, Z);
    }

    fun ScanDoor(World: Level, Target: Door, Entrance: Boolean, BothKnown: Boolean) {
        val Gap: BlockPos = DoorSpot(Target);
        if (!Loaded(World, Gap.x, Gap.z)) return;
        val State: BlockState = World.getBlockState(Gap);
        if (!Target.Scanned) {
            val Height: Int = Roof(World, Gap.x, Gap.z);
            val Found: DoorType = TypeOf(State);
            val IsDoor: Boolean = Found != DoorType.NORMAL || Height in DOOR_ROOFS || (Entrance && Height > 0) || (BothKnown && IsPassage(World, Gap, Target.Sideways()));
            if (!IsDoor) return;
            Target.Scanned = true;
            Target.Type = Strongest(Target.Type, if (Entrance && Found == DoorType.NORMAL) DoorType.ENTRANCE else Found);
        }
        Target.Opened = State.isAir || State.`is`(Blocks.BARRIER);
    }

    private fun IsPassage(World: Level, Gap: BlockPos, Sideways: Boolean): Boolean {
        val Along: Direction = if (Sideways) Direction.EAST else Direction.SOUTH;
        val Across: Direction = Along.clockWise;
        if (IsOpen(World, Gap.below())) return false;
        val Way: List<BlockPos> = listOf(Gap, Gap.relative(Along), Gap.relative(Along.opposite));
        val Sides: List<BlockPos> = listOf(Gap.relative(Across).above(), Gap.relative(Across.opposite).above());
        return (Way + Way.map(BlockPos::above) + Sides).all {
            Spot: BlockPos -> IsOpen(World, Spot);
        };
    }

    private fun IsOpen(World: Level, Spot: BlockPos): Boolean {
        return World.hasChunk(Spot.x shr CHUNK_SHIFT, Spot.z shr CHUNK_SHIFT) && World.getBlockState(Spot).getCollisionShape(World, Spot).isEmpty;
    }

    fun Core(World: Level, X: Int, Z: Int): Int {
        val Spot: BlockPos.MutableBlockPos = BlockPos.MutableBlockPos(X, CORE_TOP, Z);
        var Hash: Int = 1;
        for (Y: Int in CORE_TOP downTo CORE_BOTTOM) Hash = Hash * HASH_STEP + Token(World.getBlockState(Spot.setY(Y)).block);
        return Hash;
    }

    private fun Token(Target: Block): Int {
        return TOKENS.getOrPut(Target) {
            val Name: String = BuiltInRegistries.BLOCK.getKey(Target).toString();
            (if (Name in IGNORED || Name.endsWith(PLANKS)) AIR else Name).hashCode();
        };
    }

    private fun Roof(World: Level, X: Int, Z: Int): Int {
        val Spot: BlockPos.MutableBlockPos = BlockPos.MutableBlockPos(X, ROOF_TOP, Z);
        for (Y: Int in ROOF_TOP downTo 1) {
            val State: BlockState = World.getBlockState(Spot.setY(Y));
            if (!State.isAir && !State.`is`(Blocks.GOLD_BLOCK)) return Y;
        }
        return 0;
    }

    private fun TypeOf(State: BlockState): DoorType {
        return when {
            State.`is`(Blocks.COAL_BLOCK) -> DoorType.WITHER;
            State.`is`(Blocks.DYED_TERRACOTTA.red()) -> DoorType.BLOOD;
            State.`is`(Blocks.INFESTED_CHISELED_STONE_BRICKS) -> DoorType.ENTRANCE;
            else -> DoorType.NORMAL;
        };
    }

    fun Strongest(First: DoorType?, Second: DoorType?): DoorType? {
        if (First == null || Second == null) return First ?: Second;
        return if (First > Second) First else Second;
    }

    private fun CenterOf(Index: Int): Int {
        return CENTER + Index * CELL;
    }

    private fun Loaded(World: Level, X: Int, Z: Int): Boolean {
        return World.chunkSource.hasChunk(X shr CHUNK_SHIFT, Z shr CHUNK_SHIFT);
    }
}
