package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;

object ChatPeekModule : Module {
    private const val LINES_PER_SCROLL: Int = 7;

    override val ID: String = "chat_peek";
    override val Name: String = "Chat Peek";
    override val Description: String = "Hold Z to see the whole chat without opening it, and scroll to read older messages. Change the key in Minecraft's controls.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "Next";
    override var Enabled: Boolean = false;

    private var Peeking: Boolean = false;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Update(Game);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return mapOf();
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
        Peeking = Enabled && JiggleKeys.PEEK_CHAT.isDown && Game.gui.screen() == null;
        if (Before && !Peeking && !Chat.isChatFocused) Chat.resetChatScroll();
    }
}