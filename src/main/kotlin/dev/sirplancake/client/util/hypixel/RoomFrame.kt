package dev.sirplancake.client.util.hypixel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

data class RoomFrame(val MinX: Int, val MinZ: Int, val Turn: Rotation) {
    companion object {
        const val SIZE: Int = 31;
        private const val FAR: Int = SIZE - 1;
        private const val MIDDLE: Int = 15;
        private const val FLOOR_Y: Int = 69;

        fun Entrance(Level: BlockGetter, MinX: Int, MinZ: Int): Rotation? {
            val Found: List<Rotation> = listOfNotNull(
                if (IsDoor(Level, BlockPos(MinX + MIDDLE, FLOOR_Y, MinZ), 0, -1)) Rotation.NW else null,
                if (IsDoor(Level, BlockPos(MinX + FAR, FLOOR_Y, MinZ + MIDDLE), 1, 0)) Rotation.NE else null,
                if (IsDoor(Level, BlockPos(MinX, FLOOR_Y, MinZ + MIDDLE), -1, 0)) Rotation.SW else null,
                if (IsDoor(Level, BlockPos(MinX + MIDDLE, FLOOR_Y, MinZ + FAR), 0, 1)) Rotation.SE else null
            );
            return if (Found.size == 1) Found[0] else null;
        }

        private fun IsDoor(Level: BlockGetter, Wall: BlockPos, StepX: Int, StepZ: Int): Boolean {
            val Gap: BlockPos = Wall.offset(StepX, 0, StepZ);
            val GapState: BlockState = Level.getBlockState(Gap);
            if (GapState.`is`(Blocks.COAL_BLOCK) || GapState.`is`(Blocks.DYED_TERRACOTTA.red())) return true;
            if (Open(Level, Gap.below())) return false;
            if (!Walkable(Level, Wall) || !Walkable(Level, Gap) || !Walkable(Level, Wall.offset(StepX * 2, 0, StepZ * 2))) return false;
            for (Side: Int in intArrayOf(-1, 1)) {
                if (!Open(Level, Gap.offset(StepZ * Side, 1, StepX * Side))) return false;
            }
            return true;
        }

        private fun Walkable(Level: BlockGetter, Spot: BlockPos): Boolean {
            return Open(Level, Spot) && Open(Level, Spot.above());
        }

        private fun Open(Level: BlockGetter, Spot: BlockPos): Boolean {
            return Level.getBlockState(Spot).getCollisionShape(Level, Spot).isEmpty;
        }
    }

    enum class Rotation {
        NW, NE, SW, SE;
    }

    fun ToActual(Relative: BlockPos): BlockPos {
        return when (Turn) {
            Rotation.NW -> BlockPos(MinX + Relative.x, Relative.y, MinZ + Relative.z);
            Rotation.NE -> BlockPos(MinX + FAR - Relative.z, Relative.y, MinZ + Relative.x);
            Rotation.SW -> BlockPos(MinX + Relative.z, Relative.y, MinZ + FAR - Relative.x);
            Rotation.SE -> BlockPos(MinX + FAR - Relative.x, Relative.y, MinZ + FAR - Relative.z);
        };
    }
}
