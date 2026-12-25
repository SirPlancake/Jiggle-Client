package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.util.hypixel.Dungeon;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import kotlin.math.abs;

object FuckDioriteModule : Module {
    private const val FLOOR: Char = '7';
    private const val BOTTOM: Int = 169;
    private const val TOP: Int = 206;
    private const val REACH: Int = 3;
    private const val SCAN_TICKS: Int = 20;
    private const val SWAP_FLAGS: Int = Block.UPDATE_CLIENTS or Block.UPDATE_KNOWN_SHAPE;
    private val PILLARS: List<Pillar> = listOf(
        Pillar(46, 41, DyeColor.LIME), Pillar(46, 65, DyeColor.YELLOW),
        Pillar(100, 65, DyeColor.PURPLE), Pillar(100, 41, DyeColor.RED)
    );

    override val ID: String = "fuck_diorite";
    override val Name: String = "Fuck Diorite";
    override val Description: String = "Turns the diorite in Storm's pillars into coloured glass so you can see through it.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;

    private class Pillar(val X: Int, val Z: Int, val Dye: DyeColor) {
        fun Contains(Spot: BlockPos): Boolean {
            return Spot.y in BOTTOM..TOP && abs(Spot.x - X) <= REACH && abs(Spot.z - Z) <= REACH;
        }

        fun Glass(): BlockState {
            return Blocks.STAINED_GLASS.pick(Dye).defaultBlockState();
        }
    }

    private val Swapped: MutableMap<BlockPos, BlockState> = mutableMapOf();
    private var LastLevel: ClientLevel? = null;
    private var Pending: Boolean = true;
    private var Ticks: Int = 0;

    override fun Register() {
        ClientChunkEvents.CHUNK_LOAD.register {
            _: ClientLevel, _: LevelChunk -> Pending = true;
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return mapOf();
    }

    @JvmStatic
    fun Replace(Spot: BlockPos, State: BlockState): BlockState {
        if (!IsDiorite(State)) {
            if (Swapped.isNotEmpty()) Swapped.remove(Spot);
            return State;
        }
        if (!Enabled) return State;
        val Owner: Pillar = OwnerOf(Spot) ?: return State;
        if (!IsFloor()) return State;
        Swapped[Spot.immutable()] = State;
        return Owner.Glass();
    }

    @JvmStatic
    fun OriginalOf(Spot: BlockPos, State: BlockState): BlockState? {
        if (Swapped.isEmpty() || State != OwnerOf(Spot)?.Glass()) return null;
        return Swapped[Spot];
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        if (Level !== LastLevel) Swapped.clear();
        LastLevel = Level;
        if (Level == null) return;
        if (!Enabled || !IsFloor()) {
            Restore(Level);
            return;
        }
        if (Ticks++ % SCAN_TICKS != 0 && !Pending) return;
        Pending = false;
        for (Owner: Pillar in PILLARS) Swap(Level, Owner);
    }

    private fun Swap(Level: ClientLevel, Owner: Pillar) {
        for (Spot: BlockPos in BlockPos.betweenClosed(Owner.X - REACH, BOTTOM, Owner.Z - REACH, Owner.X + REACH, TOP, Owner.Z + REACH)) {
            val State: BlockState = Level.getBlockState(Spot);
            if (!IsDiorite(State)) continue;
            Swapped[Spot.immutable()] = State;
            Level.setBlock(Spot, Owner.Glass(), SWAP_FLAGS);
        }
    }

    private fun Restore(Level: ClientLevel) {
        for ((Spot: BlockPos, Original: BlockState) in Swapped) {
            if (Level.getBlockState(Spot) == OwnerOf(Spot)?.Glass()) Level.setBlock(Spot, Original, SWAP_FLAGS);
        }
        Swapped.clear();
    }

    private fun OwnerOf(Spot: BlockPos): Pillar? {
        return PILLARS.firstOrNull {
            Owner: Pillar -> Owner.Contains(Spot);
        };
    }

    private fun IsFloor(): Boolean {
        return Dungeon.GetFloor()?.last() == FLOOR;
    }

    private fun IsDiorite(State: BlockState): Boolean {
        return State.`is`(Blocks.DIORITE) || State.`is`(Blocks.POLISHED_DIORITE);
    }
}
