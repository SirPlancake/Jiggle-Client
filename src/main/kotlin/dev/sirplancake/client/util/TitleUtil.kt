package dev.sirplancake.client.util;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

object TitleUtil {
    fun Show(Title: Component, Subtitle: Component) {
        val Game: Minecraft = Minecraft.getInstance();
        Game.gui.hud.resetTitleTimes();
        Game.gui.hud.setSubtitle(Subtitle);
        Game.gui.hud.setTitle(Title);
    }

    fun Line(Before: String, Value: String, After: String = "!", Color: ChatFormatting = ChatFormatting.YELLOW): MutableComponent {
        return Component.literal(Before).withStyle(ChatFormatting.GRAY)
            .append(Component.literal(Value).withStyle(Color))
            .append(After);
    }
}