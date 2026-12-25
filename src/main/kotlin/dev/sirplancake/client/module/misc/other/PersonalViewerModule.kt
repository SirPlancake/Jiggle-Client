package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.widget.SecretWidget;

object PersonalViewerModule : Module {
    private const val KEY_LENGTH: Int = 64;

    override val ID: String = "personal_viewer";
    override val Name: String = "Personal Viewer";
    override val Description: String = "Shows a player's SkyBlock profile with /pv.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Other";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    val Key: StringSetting = StringSetting("api_key", "");
    override val Stored: List<Setting<*>> = listOf(Key);

    override fun Settings(): Map<String, List<SettingRow>> {
        val Field: SecretWidget = SecretWidget(Key.Value, KEY_LENGTH, "Paste your key", {
            Letter: Char -> Letter in 'a'..'z' || Letter in 'A'..'Z' || Letter in '0'..'9' || Letter == '-';
        }) {
            Value: String -> Key.Value = Value;
        };
        return linkedMapOf("Hypixel" to listOf(Filling("API Key", Field, SecretWidget.HEIGHT)));
    }
}
