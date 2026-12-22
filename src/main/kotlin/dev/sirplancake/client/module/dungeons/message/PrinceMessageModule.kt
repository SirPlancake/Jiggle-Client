package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.client.Minecraft;

object PrinceMessageModule : MessageModule("prince_message", "Prince Message", "Announces when the Prince dies.") {
    private var SaidRun: Int = 0;

    override fun Tick(Game: Minecraft) {
        if (!Enabled || !DungeonScore.InRun() || !DungeonScore.PrinceSeen || SaidRun == DungeonScore.Run) return;
        SaidRun = DungeonScore.Run;
        Send("Prince has died!");
    }
}
