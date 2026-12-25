package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.util.TitleUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

object LeapMessageModule : MessageModule("leap_message", "Leap Message", "Announces who you leaped to.") {
    private const val START: String = "You have teleported to ";
    private const val END: String = "!";

    override val Added: String = "1.0.0";

    override fun Hear(Text: String) {
        if (!Text.startsWith(START) || !Text.endsWith(END)) return;
        val Name: String = Text.removePrefix(START).removeSuffix(END);
        Title(Component.literal("Leaped").withStyle(ChatFormatting.AQUA), TitleUtil.Line("You are now with ", Name));
        Send("Leaped to " + Name + "!");
    }
}
