package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.BooleanSetting;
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
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;

object LightsDeviceModule : Module {
    private const val SPREAD: Int = 4;
    private val CENTER: BlockPos = BlockPos(60, 134, 142);
    private val SPOTS: List<BlockPos> = BlockPos.betweenClosed(CENTER.offset(-SPREAD, -SPREAD, -SPREAD), CENTER.offset(SPREAD, SPREAD, SPREAD)).map(BlockPos::immutable);
    private val AREA: DeviceArea = DeviceArea(Vec3.atCenterOf(CENTER));

    override val ID: String = "lights_device";
    override val Name: String = "Lights Device";
    override val Description: String = "Shows which levers still have to be flipped on the lights device.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;
    private val LeverColor: IntSetting = IntSetting("lever_color", 0x5500FF50);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(LeverColor, ThroughWalls);

    private var Levers: List<BlockPos> = listOf();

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
            SettingRows.Color("Lever Color", LeverColor),
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger()
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        Levers = if (Enabled && Level != null && AREA.IsNear()) Find(Level) else listOf();
    }

    private fun Find(Level: ClientLevel): List<BlockPos> {
        return SPOTS.filter {
            Spot: BlockPos -> IsOff(Level, Spot);
        };
    }

    private fun IsOff(Level: ClientLevel, Spot: BlockPos): Boolean {
        val State: BlockState = Level.getBlockState(Spot);
        if (State.block !is LeverBlock || State.getValue(LeverBlock.POWERED)) return false;
        return Level.getBlockState(Spot.relative(Behind(State))).block is RedstoneLampBlock;
    }

    private fun Behind(State: BlockState): Direction {
        return when (State.getValue(LeverBlock.FACE)) {
            AttachFace.FLOOR -> Direction.DOWN;
            AttachFace.CEILING -> Direction.UP;
            else -> State.getValue(LeverBlock.FACING).opposite;
        };
    }

    private fun Render(Context: WorldContext) {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        for (Spot: BlockPos in Levers) WorldRenderUtil.BlockBox(Context, Level, Spot, LeverColor.Value, ThroughWalls.Value);
    }
}
