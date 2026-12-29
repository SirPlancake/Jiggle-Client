package dev.sirplancake.client.module;

import dev.sirplancake.client.module.dungeons.automation.AutoCloseChestsModule;
import dev.sirplancake.client.module.dungeons.automation.AutoGFSModule;
import dev.sirplancake.client.module.dungeons.automation.AutoLoadoutModule;
import dev.sirplancake.client.module.dungeons.automation.AutoTerminalsModule;
import dev.sirplancake.client.module.dungeons.esp.DoorESPModule;
import dev.sirplancake.client.module.dungeons.esp.EntityESPModule;
import dev.sirplancake.client.module.dungeons.esp.StarredMobESPModule;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.module.mining.render.CommissionsModule;
import dev.sirplancake.client.module.mining.render.CorpseESPModule;
import dev.sirplancake.client.module.mining.render.PowderChestESPModule;
import dev.sirplancake.client.module.mining.render.TitaniumHighlightModule;
import dev.sirplancake.client.module.misc.automation.AutoClickerModule;
import dev.sirplancake.client.module.dungeons.message.BearMessageModule;
import dev.sirplancake.client.module.dungeons.message.CryptsMessageModule;
import dev.sirplancake.client.module.dungeons.message.LeapMessageModule;
import dev.sirplancake.client.module.dungeons.message.MelodyMessageModule;
import dev.sirplancake.client.module.dungeons.message.MimicMessageModule;
import dev.sirplancake.client.module.dungeons.message.PrinceMessageModule;
import dev.sirplancake.client.module.dungeons.message.ScoreMessageModule;
import dev.sirplancake.client.module.dungeons.misc.BloodCampModule;
import dev.sirplancake.client.module.dungeons.misc.ChestProfitModule;
import dev.sirplancake.client.module.dungeons.misc.DragonsModule;
import dev.sirplancake.client.module.dungeons.misc.DungeonMapModule;
import dev.sirplancake.client.module.dungeons.misc.MaskTimersModule;
import dev.sirplancake.client.module.dungeons.misc.RunSplitsModule;
import dev.sirplancake.client.module.dungeons.misc.FuckDioriteModule;
import dev.sirplancake.client.module.dungeons.misc.LeapMenuModule;
import dev.sirplancake.client.module.dungeons.misc.MageBeamModule;
import dev.sirplancake.client.module.dungeons.misc.NecronSpotModule;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.dungeons.misc.SpiritESPModule;
import dev.sirplancake.client.module.dungeons.misc.TerminalWaypointsModule;
import dev.sirplancake.client.module.dungeons.solver.ArrowAlignModule;
import dev.sirplancake.client.module.dungeons.solver.BlazeModule;
import dev.sirplancake.client.module.dungeons.solver.BoulderModule;
import dev.sirplancake.client.module.dungeons.solver.CreeperBeamsModule;
import dev.sirplancake.client.module.dungeons.solver.IceFillModule;
import dev.sirplancake.client.module.dungeons.solver.IcePathModule;
import dev.sirplancake.client.module.dungeons.solver.LightsDeviceModule;
import dev.sirplancake.client.module.dungeons.solver.QuizModule;
import dev.sirplancake.client.module.dungeons.solver.SimonSaysModule;
import dev.sirplancake.client.module.dungeons.solver.TeleportMazeModule;
import dev.sirplancake.client.module.dungeons.solver.ThreeWeirdosModule;
import dev.sirplancake.client.module.dungeons.solver.TicTacToeModule;
import dev.sirplancake.client.module.dungeons.solver.WaterBoardModule;
import dev.sirplancake.client.module.misc.automation.AutoExperimentsModule;
import dev.sirplancake.client.module.misc.automation.AutoTipModule;
import dev.sirplancake.client.module.misc.automation.MuseumCrafterModule;
import dev.sirplancake.client.module.misc.other.DiscordPresenceModule;
import dev.sirplancake.client.module.misc.other.LagDetectorModule;
import dev.sirplancake.client.module.misc.other.AuctionBazaarModule;
import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import dev.sirplancake.client.module.misc.render.ArrowTracerModule;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import dev.sirplancake.client.module.misc.render.CustomHotbarModule;
import dev.sirplancake.client.module.misc.render.EnchantListModule;
import dev.sirplancake.client.module.misc.render.HideEffectsModule;
import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import dev.sirplancake.client.module.misc.render.PetPanelModule;
import dev.sirplancake.client.module.misc.render.TooltipScrollingModule;

object ModuleManager {
    val MODULES: List<Module> = listOf(TicTacToeModule, ThreeWeirdosModule, BoulderModule, IceFillModule, IcePathModule, WaterBoardModule, BlazeModule, CreeperBeamsModule, QuizModule, TeleportMazeModule, TerminalSolverModule, SimonSaysModule, LightsDeviceModule, ArrowAlignModule, DungeonMapModule, StarredMobESPModule, EntityESPModule, DoorESPModule, TerminalWaypointsModule, NecronSpotModule, FuckDioriteModule, ScoreMessageModule, CryptsMessageModule, PrinceMessageModule, LeapMessageModule, AutoLoadoutModule, SpiritESPModule, MimicMessageModule, BearMessageModule, MelodyMessageModule, LeapMenuModule, PartyFinderModule, ChestProfitModule, RunSplitsModule, MaskTimersModule, MageBeamModule, BloodCampModule, DragonsModule, AutoTerminalsModule, AutoGFSModule, AutoCloseChestsModule, PowderChestESPModule, TitaniumHighlightModule, CorpseESPModule, CommissionsModule, AutoExperimentsModule, MuseumCrafterModule, AutoClickerModule, AutoTipModule, ArrowTracerModule, HidePlayersModule, HideEffectsModule, CustomChatModule, CustomHotbarModule, PetPanelModule, EnchantListModule, TooltipScrollingModule, PersonalViewerModule, AuctionBazaarModule, LagDetectorModule, DiscordPresenceModule);

    fun Register() {
        MODULES.forEach {
            Module: Module -> Module.Register();
        };
    }
}
