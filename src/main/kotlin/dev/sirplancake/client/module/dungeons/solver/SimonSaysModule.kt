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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

object SimonSaysModule : Module {
    private const val BUTTON_X: Int = 110;
    private const val BOARD_X: Int = 111;
    private val ROWS: IntRange = 120..123;
    private val COLUMNS: IntRange = 92..95;
    private val START: BlockPos = BlockPos(110, 121, 91);
    private val AREA: DeviceArea = DeviceArea(Vec3(110.5, 121.5, 93.5));

    override val ID: String = "simon_says";
    override val Name: String = "Simon Says";
    override val Description: String = "Shows which Simon Says button to press next.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;
    private val HighlightColor: IntSetting = IntSetting("highlight_color", 0x3300FF50);
    private val FollowingColor: IntSetting = IntSetting("next_color", 0x33FFAA00);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(HighlightColor, FollowingColor, Tracer, ThroughWalls);

    private val Order: MutableList<BlockPos> = mutableListOf();
    private val Lit: MutableSet<BlockPos> = mutableSetOf();
    private val Held: MutableSet<BlockPos> = mutableSetOf();
    private var Progress: Int = 0;
    private var StartHeld: Boolean = false;
    private var Near: Boolean = false;
    private var LastLevel: ClientLevel? = null;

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
            SettingRows.Color("Highlight Color", HighlightColor),
            SettingRows.Color("Following Color", FollowingColor),
            SettingRows.Toggle("Tracer", Tracer),
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger()
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        if (Level !== LastLevel) Restart();
        LastLevel = Level;
        Near = Enabled && Level != null && AREA.IsNear();
        if (Level == null || !Near) return;
        val Started: Boolean = IsPressed(Level.getBlockState(START));
        if (Started && !StartHeld) Restart();
        StartHeld = Started;
        for (Row: Int in ROWS) {
            for (Column: Int in COLUMNS) Watch(Level, BlockPos(BUTTON_X, Row, Column));
        }
    }

    private fun Watch(Level: ClientLevel, Button: BlockPos) {
        val Glowing: Boolean = Level.getBlockState(BlockPos(BOARD_X, Button.y, Button.z)).`is`(Blocks.SEA_LANTERN);
        if (!Glowing) Lit.remove(Button);
        if (Glowing && Lit.add(Button)) {
            if (Button !in Order) Order.add(Button);
            Progress = 0;
        }
        val Pressed: Boolean = IsPressed(Level.getBlockState(Button));
        if (!Pressed) Held.remove(Button);
        if (Pressed && Held.add(Button) && Order.getOrNull(Progress) == Button) Progress++;
    }

    private fun Restart() {
        Order.clear();
        Lit.clear();
        Held.clear();
        Progress = 0;
    }

    private fun IsPressed(State: BlockState): Boolean {
        return State.block is ButtonBlock && State.getValue(ButtonBlock.POWERED);
    }

    private fun Render(Context: WorldContext) {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        val Next: BlockPos = Order.getOrNull(Progress) ?: return;
        if (!Near || Level.getBlockState(Next).block !is ButtonBlock) return;
        WorldRenderUtil.BlockBox(Context, Level, Next, HighlightColor.Value, ThroughWalls.Value);
        if (Tracer.Value) WorldRenderUtil.BlockTracer(Context, Level, Next, HighlightColor.Value, ThroughWalls.Value);
        WorldRenderUtil.BlockBox(Context, Level, Order.getOrNull(Progress + 1) ?: return, FollowingColor.Value, ThroughWalls.Value);
    }
}
