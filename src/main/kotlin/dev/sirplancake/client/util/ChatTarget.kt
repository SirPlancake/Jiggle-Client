package dev.sirplancake.client.util;

import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.util.hypixel.DungeonParty;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

object ChatTarget {
    const val PARTY: String = "Party";
    const val GLOBAL: String = "Global";
    const val ONLY_ME: String = "Only Me";
    private const val PREFIX: String = "[JC] ";
    private val OPTIONS: List<String> = listOf(PARTY, GLOBAL, ONLY_ME);
    private val COMMANDS: Map<String, String> = mapOf(PARTY to "pc ", GLOBAL to "ac ");
    private val Queue: ChatQueue = ChatQueue(PREFIX) {
        Command: String -> Minecraft.getInstance().player?.connection?.sendCommand(Command);
    };

    fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            _: Minecraft -> Flush();
        };
        ChatEvents.Register {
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
        if (Option.Value == PARTY && !DungeonParty.HasTeammates()) return;
        val Command: String? = COMMANDS[Option.Value];
        if (Command == null) {
            ChatUtil.Send(Text);
            return;
        }
        Queue.Add(Command, Text, Urgent, System.currentTimeMillis());
        Flush();
    }

    private fun Flush() {
        if (Minecraft.getInstance().player != null) Queue.Flush(System.currentTimeMillis());
    }

    private fun Hear(Text: String) {
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return;
        Queue.Hear(Text, Player.name.string, System.currentTimeMillis());
    }
}