package dev.sirplancake.client.util;

import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.ARGB;

object ChatUtil {
    private const val PURPLE: Int = 0xFFA855F7.toInt();
    private const val BLUE: Int = 0xFF3B82F6.toInt();
    private const val ARROW: String = " -> ";

    fun Send(Text: String) {
        Send(Component.literal(Text));
    }

    fun Send(Text: MutableComponent) {
        Minecraft.getInstance().gui.chatListener().handleSystemMessage(Prefix().append(Component.empty().withColor(ThemeUtil.FOREGROUND).append(Text)), false);
    }

    fun Prefix(): MutableComponent {
        return Component.literal("[").withColor(ThemeUtil.MUTED_FOREGROUND)
            .append(Gradient(JiggleClient.NAME))
            .append(Component.literal("]" + ARROW).withColor(ThemeUtil.MUTED_FOREGROUND));
    }

    private fun Gradient(Text: String): MutableComponent {
        val Result: MutableComponent = Component.empty();
        val Last: Int = (Text.length - 1).coerceAtLeast(1);
        Text.forEachIndexed {
            Index: Int, Letter: Char -> Result.append(Component.literal(Letter.toString()).withColor(ARGB.srgbLerp(Index.toFloat() / Last, PURPLE, BLUE)));
        };
        return Result;
    }
}
