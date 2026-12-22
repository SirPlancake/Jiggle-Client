package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.client.Minecraft;

object MimicMessageModule : MessageModule("mimic_message", "Mimic Message", "Announces when the Mimic dies.", "F6/M6, F7/M7") {
    private var SaidRun: Int = 0;

    override fun Tick(Game: Minecraft) {
        if (!Enabled || !DungeonScore.InRun() || !DungeonScore.MimicSeen || SaidRun == DungeonScore.Run) return;
        SaidRun = DungeonScore.Run;
        Send("Mimic has died!");
    }
}
