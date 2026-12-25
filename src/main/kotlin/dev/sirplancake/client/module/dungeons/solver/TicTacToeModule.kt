package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.VoxelShape;

object TicTacToeModule : Module {
    private const val SCAN_TICKS: Int = 5;
    private const val INFLATE: Double = 0.002;

    override val ID: String = "tic_tac_toe";
    override val Name: String = "Tic Tac Toe";
    override val Description: String = "Highlights the button that wins or draws the Tic Tac Toe puzzle.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val HighlightColor: IntSetting = IntSetting("highlight_color", 0x3300FF50);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(HighlightColor, Tracer, ThroughWalls);
    private var Highlights: List<BlockPos> = listOf();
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
            Fixed("Highlight Color", ColorWidget(HighlightColor.Value) {
                Value: Int -> HighlightColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Tracer", SwitchWidget(Tracer.Value) {
                Value: Boolean -> Tracer.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger()
        ));
    }

    private fun Tick(Game: Minecraft) {
        Ticks = (Ticks + 1) % SCAN_TICKS;
        if (Ticks != 0) return;
        val Level: ClientLevel? = Game.level;
        val Player: LocalPlayer? = Game.player;
        if (!Enabled || Level == null || Player == null || !HypixelUtil.IsDungeon()) {
            Highlights = listOf();
            return;
        }
        val Board: TicTacToeBoard? = TicTacToeBoard.Read(Level, Player);
        Highlights = if (Board == null) listOf() else TicTacToeSolver.BestMoves(Board.Cells).mapNotNull {
            Index: Int -> Board.Buttons[Index];
        };
    }

    private fun Render(Context: WorldContext) {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        if (!Enabled) return;
        Highlights.forEach {
            Spot: BlockPos ->
            val Shape: VoxelShape = Level.getBlockState(Spot).getShape(Level, Spot);
            if (!Shape.isEmpty) WorldRenderUtil.Box(Context, Shape.bounds().move(Spot).inflate(INFLATE), HighlightColor.Value, ThroughWalls.Value);
            if (Tracer.Value) WorldRenderUtil.BlockTracer(Context, Level, Spot, HighlightColor.Value, ThroughWalls.Value);
        };
    }
}
