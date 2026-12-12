package dev.sirplancake.client.module;

import dev.sirplancake.client.module.dungeons.solver.ThreeWeirdosModule;
import dev.sirplancake.client.module.dungeons.solver.TicTacToeModule;

object ModuleManager {
    val MODULES: List<Module> = listOf(TicTacToeModule, ThreeWeirdosModule);

    fun Register() {
        MODULES.forEach {
            Module: Module -> Module.Register();
        };
    }
}
