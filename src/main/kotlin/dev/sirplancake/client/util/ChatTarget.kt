package dev.sirplancake.client.util;

import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SelectWidget;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

object ChatTarget {
    const val PARTY: String = "Party";
    const val GLOBAL: String = "Global";
    const val ONLY_ME: String = "Only Me";
    private const val PREFIX: String = "[JC] ";
    private const val COOLDOWN: String = "This command is on cooldown!";
    private const val GAP_MILLIS: Long = 1200L;
    private const val EXPIRE_MILLIS: Long = 15000L;
    private val OPTIONS: List<String> = listOf(PARTY, GLOBAL, ONLY_ME);
    private val COMMANDS: Map<String, String> = mapOf(PARTY to "pc ", GLOBAL to "ac ");
    private val Waiting: ArrayDeque<Message> = ArrayDeque();
    private var Last: Message? = null;
    private var SentAt: Long = 0;

    private class Message(val Command: String, val MadeAt: Long);

    fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            _: Minecraft -> Flush();
        };
        ClientReceiveMessageEvents.GAME.register {
            Text: Component, Overlay: Boolean -> if (!Overlay) Hear(Text.string);
        };
    }

    fun Setting(): StringSetting {
        return StringSetting("send_to", PARTY);
    }

    fun Row(Option: StringSetting): SettingRow {
        val Current: String = if (Option.Value in OPTIONS) Option.Value else PARTY;
        return Fixed("Send To", SelectWidget(OPTIONS, setOf(Current)) {
            Chosen: Set<String> -> Chosen.firstOrNull()?.let {
                Value: String -> Option.Value = Value;
            };
        }, SelectWidget.WIDTH, SelectWidget.HEIGHT);
    }

    fun Send(Option: StringSetting, Text: String, Urgent: Boolean = false) {
        val Command: String? = COMMANDS[Option.Value];
        if (Command == null) {
            ChatUtil.Send(Text);
            return;
        }
        val Added: Message = Message(Command + PREFIX + Text, System.currentTimeMillis());
        if (Urgent) Waiting.addFirst(Added) else Waiting.addLast(Added);
        Flush();
    }

    private fun Flush() {
        val Now: Long = System.currentTimeMillis();
        Waiting.removeAll {
            Item: Message -> Now - Item.MadeAt > EXPIRE_MILLIS;
        };
        if (Now - SentAt < GAP_MILLIS) return;
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return;
        val Next: Message = Waiting.removeFirstOrNull() ?: return;
        Last = Next;
        SentAt = Now;
        Player.connection.sendCommand(Next.Command);
    }

    private fun Hear(Text: String) {
        val Sent: Message = Last ?: return;
        if (Text.contains(COOLDOWN)) Retry();
        else if (Text.contains(PREFIX + Sent.Command.substringAfter(PREFIX))) Last = null;
    }

    private fun Retry() {
        val Rejected: Message = Last ?: return;
        Last = null;
        if (System.currentTimeMillis() - SentAt > GAP_MILLIS) return;
        Waiting.addFirst(Rejected);
        SentAt = System.currentTimeMillis();
    }
}
