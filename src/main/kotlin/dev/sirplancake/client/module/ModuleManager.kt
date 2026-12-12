package dev.sirplancake.client.module;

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

object ModuleManager {
    val MODULES: List<Module> = listOf(TicTacToeModule, ThreeWeirdosModule, BoulderModule, IceFillModule, IcePathModule, WaterBoardModule, BlazeModule, CreeperBeamsModule, QuizModule, TeleportMazeModule);

    fun Register() {
        MODULES.forEach {
            Module: Module -> Module.Register();
        };
    }
}
