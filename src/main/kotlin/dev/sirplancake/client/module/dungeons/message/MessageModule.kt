package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.ChatTarget;
import dev.sirplancake.client.util.TitleUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

abstract class MessageModule(override val ID: String, override val Name: String, override val Description: String, override val Floors: String = "", TitleOn: Boolean = false) : Module {
    private val Codes: Regex = Regex("§.");
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Messages";
    override var Enabled: Boolean = false;
    protected val SendTo: StringSetting = ChatTarget.Setting();
    protected val ShowTitle: BooleanSetting = BooleanSetting("title", TitleOn);
    protected val SendChat: BooleanSetting = BooleanSetting("chat", true);
    override val Stored: List<Setting<*>> = listOf(ShowTitle, SendChat, SendTo);

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (Enabled && !Overlay) Hear(Plain(Message.string));
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Show As" to listOf(
            SettingRows.Toggle("Title", ShowTitle),
            SettingRows.Toggle("Chat Message", SendChat),
            ChatTarget.Row(SendTo)
        ));
    }

    protected open fun Tick(Game: Minecraft) {
    }

    protected open fun Hear(Text: String) {
    }

    protected fun Plain(Text: String): String {
        return Text.replace(Codes, "").trim();
    }

    protected fun Send(Text: String, Urgent: Boolean = false) {
        if (SendChat.Value) ChatTarget.Send(SendTo, Text, Urgent);
    }

    protected fun Title(Title: Component, Subtitle: Component) {
        if (ShowTitle.Value) TitleUtil.Show(Title, Subtitle);
    }
}
