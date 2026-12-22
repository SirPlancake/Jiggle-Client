package dev.sirplancake.client.module.dungeons.misc;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

class SpiritLights {
    companion object {
        private const val LIGHTS_Y: Int = 77;
        private const val ARENA_START: Int = -40;
        private const val ARENA_END: Int = 50;
        private const val MIN_LIGHTS: Int = 10;
    }

    private val Decoration: MutableSet<BlockPos> = mutableSetOf();
    private var Unlit: Set<BlockPos> = setOf();
    private var Lit: Int = 0;
    private var Full: Boolean = false;

    fun JustFilled(Level: ClientLevel): Boolean {
        val WasFull: Boolean = Full;
        Scan(Level);
        Full = Lit >= MIN_LIGHTS && Unlit.isEmpty();
        return Full && !WasFull;
    }

    fun OnBearSpawned() {
        if (Lit < MIN_LIGHTS || Unlit.size >= Lit) return;
        Decoration.addAll(Unlit);
        Full = true;
    }

    fun Summary(): String {
        return Lit.toString() + " lit, " + Unlit.size + " unlit";
    }

    private fun Scan(Level: ClientLevel) {
        val Dark: MutableSet<BlockPos> = mutableSetOf();
        val Spot: BlockPos.MutableBlockPos = BlockPos.MutableBlockPos();
        Lit = 0;
        for (X: Int in ARENA_START..ARENA_END) {
            for (Z: Int in ARENA_START..ARENA_END) {
                val State: BlockState = Level.getBlockState(Spot.set(X, LIGHTS_Y, Z));
                if (State.`is`(Blocks.SEA_LANTERN)) Lit++;
                if (State.`is`(Blocks.COAL_BLOCK) && Spot !in Decoration) Dark.add(Spot.immutable());
            }
        }
        Unlit = Dark;
    }
}
