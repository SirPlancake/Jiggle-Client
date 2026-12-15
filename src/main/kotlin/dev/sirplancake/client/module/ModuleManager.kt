package dev.sirplancake.client.module;

import dev.sirplancake.client.module.dungeons.automation.AutoLoadoutModule;
import dev.sirplancake.client.module.dungeons.automation.AutoTerminalsModule;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.module.misc.automation.AutoClickerModule;
import dev.sirplancake.client.module.dungeons.misc.DungeonMessagesModule;
import dev.sirplancake.client.module.dungeons.misc.DungeonScoreModule;
import dev.sirplancake.client.module.fishing.misc.FishingMessagesModule;
import dev.sirplancake.client.module.dungeons.solver.BlazeModule;
import dev.sirplancake.client.module.dungeons.solver.BoulderModule;
import dev.sirplancake.client.module.dungeons.solver.CreeperBeamsModule;
import dev.sirplancake.client.module.dungeons.solver.IceFillModule;
import dev.sirplancake.client.module.dungeons.solver.IcePathModule;
import dev.sirplancake.client.module.dungeons.solver.QuizModule;
import dev.sirplancake.client.module.dungeons.solver.TeleportMazeModule;
import dev.sirplancake.client.module.dungeons.solver.ThreeWeirdosModule;
import dev.sirplancake.client.module.dungeons.solver.TicTacToeModule;
import dev.sirplancake.client.module.dungeons.solver.WaterBoardModule;
import dev.sirplancake.client.module.misc.automation.AutoExperimentsModule;
import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import dev.sirplancake.client.module.misc.render.HidePlayersModule;

object ModuleManager {
    val MODULES: List<Module> = listOf(TicTacToeModule, ThreeWeirdosModule, BoulderModule, IceFillModule, IcePathModule, WaterBoardModule, BlazeModule, CreeperBeamsModule, QuizModule, TeleportMazeModule, TerminalSolverModule, DungeonMessagesModule, DungeonScoreModule, AutoLoadoutModule, AutoTerminalsModule, AutoExperimentsModule, AutoClickerModule, HidePlayersModule, PersonalViewerModule, FishingMessagesModule);

    fun Register() {
        MODULES.forEach {
            Module: Module -> Module.Register();
        };
    }
}
