package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

object CryptsMessageModule : MessageModule("crypts_message", "Crypts Message", "Announces each crypt killed, up to the 5 that count.") {
    private const val CHECK_TICKS: Int = 5;
    private const val MAX_CRYPTS: Int = 5;

    private var Said: Int = 0;
    private var Run: Int = 0;

    override fun Tick(Game: Minecraft) {
        val Player: LocalPlayer? = Game.player;
        if (Player != null && Player.tickCount % CHECK_TICKS != 0) return;
        if (!Enabled || Player == null || !DungeonScore.InRun()) return;
        if (Run != DungeonScore.Run) Said = 0;
        Run = DungeonScore.Run;
        val Killed: Int = minOf(Dungeon.GetCrypts(), MAX_CRYPTS);
        if (Killed <= Said) return;
        Said = Killed;
        Send("Killed " + Killed + "/" + MAX_CRYPTS + " Crypts!");
    }
}
