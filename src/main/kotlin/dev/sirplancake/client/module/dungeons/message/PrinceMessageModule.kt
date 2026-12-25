package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.util.TitleUtil;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

object PrinceMessageModule : MessageModule("prince_message", "Prince Message", "Announces when the Prince dies.", TitleOn = true) {
    override val Added: String = "1.0.0";

    private var SaidRun: Int = 0;

    override fun Tick(Game: Minecraft) {
        if (!Enabled || !DungeonScore.InRun() || !DungeonScore.PrinceSeen || SaidRun == DungeonScore.Run) return;
        SaidRun = DungeonScore.Run;
        Title(Component.literal("Prince Dead").withStyle(ChatFormatting.GOLD), TitleUtil.Line("You gained ", "+1 score"));
        Send("Prince has died!");
    }
}
