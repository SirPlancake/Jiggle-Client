package dev.sirplancake.client.screen;

import dev.sirplancake.client.module.dungeons.misc.LeapMenuModule;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import net.minecraft.client.gui.screens.Screen;

object ScreenCover {
    @JvmStatic
    fun Covers(Open: Screen): Boolean {
        return LeapMenuModule.Handles(Open) || PartyFinderModule.Handles(Open) || TerminalSolverModule.Handles(Open);
    }
}