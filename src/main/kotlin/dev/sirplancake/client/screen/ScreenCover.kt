package dev.sirplancake.client.screen;

import dev.sirplancake.client.module.dungeons.misc.LeapMenuModule;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.module.misc.other.AuctionBazaarModule;
import net.minecraft.client.gui.screens.Screen;

object ScreenCover {
    @JvmStatic
    fun Covers(Open: Screen): Boolean {
        return LeapMenuModule.Handles(Open) || PartyFinderModule.Handles(Open) || AuctionBazaarModule.Handles(Open) || TerminalSolverModule.Handles(Open);
    }

    @JvmStatic
    fun KeepsMouse(): Boolean {
        return PartyFinderModule.KeepsMouse() || AuctionBazaarModule.KeepsMouse();
    }
}