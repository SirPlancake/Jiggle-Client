package dev.sirplancake.client.hud.chat;

import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;

object ChatPeek {
    private const val LINES_PER_SCROLL: Int = 7;

    private var Peeking: Boolean = false;

    fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Update(Game);
        };
    }

    @JvmStatic
    fun IsPeeking(): Boolean {
        return Peeking && Minecraft.getInstance().gui.screen() == null;
    }

    @JvmStatic
    fun Scroll(Up: Double): Boolean {
        if (!IsPeeking()) return false;
        val Game: Minecraft = Minecraft.getInstance();
        val Lines: Int = if (Game.hasShiftDown()) 1 else LINES_PER_SCROLL;
        Game.gui.hud.chat.scrollChat((Up.coerceIn(-1.0, 1.0) * Lines).toInt());
        return true;
    }

    private fun Update(Game: Minecraft) {
        val Before: Boolean = Peeking;
        val Chat: ChatComponent = Game.gui.hud.chat;
        Peeking = CustomChatModule.Enabled && CustomChatModule.Peek.Value && JiggleKeys.PEEK_CHAT.isDown && Game.gui.screen() == null;
        if (Before && !Peeking && !Chat.isChatFocused) Chat.resetChatScroll();
    }
}