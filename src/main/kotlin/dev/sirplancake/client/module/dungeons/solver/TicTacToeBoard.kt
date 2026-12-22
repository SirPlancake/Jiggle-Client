package dev.sirplancake.client.module.dungeons.solver;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;

class TicTacToeBoard(val Cells: IntArray, val Buttons: Map<Int, BlockPos>) {
    companion object {
        const val EMPTY: Int = 0;
        const val CROSS: Int = 1;
        const val CIRCLE: Int = 2;
        private const val SIZE: Int = 3;
        private const val SEARCH_RADIUS: Double = 16.0;
        private const val BUTTON_REACH: Int = 2;
        private const val SAMPLE_PIXEL: Int = 8256;
        private const val CROSS_COLOR: Int = 114;
        private const val CIRCLE_COLOR: Int = 33;

        fun Read(Level: ClientLevel, Player: LocalPlayer): TicTacToeBoard? {
            val Frames: List<ItemFrame> = Level.getEntitiesOfClass(ItemFrame::class.java, AABB(Player.blockPosition()).inflate(SEARCH_RADIUS)) {
                Frame: ItemFrame -> MapItem.getSavedData(Frame.item, Level) != null;
            };
            return Frames.groupBy {
                Frame: ItemFrame -> Frame.direction to Depth(Frame.blockPosition(), Frame.direction);
            }.values.firstNotNullOfOrNull {
                Wall: List<ItemFrame> -> Build(Level, Wall);
            };
        }

        private fun Build(Level: ClientLevel, Wall: List<ItemFrame>): TicTacToeBoard? {
            val Facing: Direction = Wall.first().direction;
            val Marks: Map<BlockPos, Int> = Wall.associate {
                Frame: ItemFrame -> Frame.blockPosition() to Symbol(MapItem.getSavedData(Frame.item, Level));
            };
            if (Marks.containsValue(EMPTY)) return null;
            val Presses: List<BlockPos> = FindButtons(Level, Marks.keys, Facing);
            val Spots: List<BlockPos> = Marks.keys.toList() + Presses;
            val Left: Int = Spots.minOf {
                Spot: BlockPos -> Across(Spot, Facing);
            };
            val Top: Int = Spots.maxOf {
                Spot: BlockPos -> Spot.y;
            };
            val Outside: Boolean = Spots.any {
                Spot: BlockPos -> Across(Spot, Facing) - Left !in 0 until SIZE || Top - Spot.y !in 0 until SIZE;
            };
            if (Spots.size != SIZE * SIZE || Outside) return null;
            val Cells: IntArray = IntArray(SIZE * SIZE);
            val Buttons: MutableMap<Int, BlockPos> = mutableMapOf();
            Marks.forEach {
                Spot: BlockPos, Mark: Int -> Cells[Index(Spot, Facing, Left, Top)] = Mark;
            };
            Presses.forEach {
                Spot: BlockPos -> Buttons[Index(Spot, Facing, Left, Top)] = Spot;
            };
            return if (Buttons.size + Marks.size == SIZE * SIZE) TicTacToeBoard(Cells, Buttons) else null;
        }

        private fun FindButtons(Level: ClientLevel, Marks: Set<BlockPos>, Facing: Direction): List<BlockPos> {
            val Side: Direction = Facing.clockWise;
            return Marks.flatMap {
                Mark: BlockPos -> (-BUTTON_REACH..BUTTON_REACH).flatMap {
                    Step: Int -> (-BUTTON_REACH..BUTTON_REACH).map {
                        Rise: Int -> Mark.relative(Side, Step).above(Rise);
                    };
                };
            }.distinct().filter {
                Spot: BlockPos -> IsButton(Level.getBlockState(Spot), Facing);
            };
        }

        private fun IsButton(State: BlockState, Facing: Direction): Boolean {
            return State.`is`(Blocks.STONE_BUTTON) && State.getValue(FaceAttachedHorizontalDirectionalBlock.FACE) == AttachFace.WALL && State.getValue(FaceAttachedHorizontalDirectionalBlock.FACING) == Facing;
        }

        private fun Symbol(Data: MapItemSavedData?): Int {
            val Color: Int = (Data?.colors?.getOrNull(SAMPLE_PIXEL) ?: return EMPTY).toInt() and 0xFF;
            return when (Color) {
                CROSS_COLOR -> CROSS;
                CIRCLE_COLOR -> CIRCLE;
                else -> EMPTY;
            };
        }

        private fun Depth(Spot: BlockPos, Facing: Direction): Int {
            return Spot.get(Facing.axis);
        }

        private fun Across(Spot: BlockPos, Facing: Direction): Int {
            return Spot.get(Facing.clockWise.axis) * Facing.clockWise.axisDirection.step;
        }

        private fun Index(Spot: BlockPos, Facing: Direction, Left: Int, Top: Int): Int {
            return (Top - Spot.y) * SIZE + Across(Spot, Facing) - Left;
        }
    }
}
