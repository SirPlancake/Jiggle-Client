package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.util.hypixel.RoomFrame;
import net.minecraft.client.multiplayer.ClientLevel;

object RoomChunks {
    private const val CHUNK_SHIFT: Int = 4;

    fun AreLoaded(Level: ClientLevel, MinX: Int, MinZ: Int): Boolean {
        return Chunks(MinX).all {
            X: Int -> Chunks(MinZ).all {
                Z: Int -> Level.chunkSource.hasChunk(X, Z);
            };
        };
    }

    private fun Chunks(Corner: Int): IntRange {
        return (Corner shr CHUNK_SHIFT)..(Corner + RoomFrame.SIZE - 1 shr CHUNK_SHIFT);
    }
}
