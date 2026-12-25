package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.util.TitleUtil;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

object MimicMessageModule : MessageModule("mimic_message", "Mimic Message", "Announces when the Mimic dies.", "F6/M6, F7/M7", true) {
    override val Added: String = "1.0.0";

    private var SaidRun: Int = 0;

    override fun Tick(Game: Minecraft) {
        if (!Enabled || !DungeonScore.InRun() || !DungeonScore.MimicSeen || SaidRun == DungeonScore.Run) return;
        SaidRun = DungeonScore.Run;
        Title(Component.literal("Mimic Dead").withStyle(ChatFormatting.RED), TitleUtil.Line("You gained ", "+2 score"));
        Send("Mimic has died!");
    }
}
