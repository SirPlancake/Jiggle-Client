package dev.sirplancake.client.util;

import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SelectWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

object ChatTarget {
    const val PARTY: String = "Party";
    const val GLOBAL: String = "Global";
    const val ONLY_ME: String = "Only Me";
    private const val PREFIX: String = "[JC] ";
    private val OPTIONS: List<String> = listOf(PARTY, GLOBAL, ONLY_ME);
    private val COMMANDS: Map<String, String> = mapOf(PARTY to "pc ", GLOBAL to "ac ");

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

    fun Send(Option: StringSetting, Text: String) {
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return;
        val Command: String? = COMMANDS[Option.Value];
        if (Command == null) {
            ChatUtil.Send(Text);
            return;
        }
        Player.connection.sendCommand(Command + PREFIX + Text);
    }
}
