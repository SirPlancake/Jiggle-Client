package dev.sirplancake.client.module;

import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.screen.SettingRow;

interface Module {
    companion object {
        const val DUNGEONS: Int = 0;
        const val FISHING: Int = 1;
        const val MISCELLANEOUS: Int = 2;
    }

    val ID: String;
    val Name: String;
    val Description: String;
    val Category: Int;
    val Tab: String;
    var Enabled: Boolean;
    val Dangerous: Boolean
        get() = false;
    val Stored: List<Setting<*>>
        get() = listOf();

    fun Register() {
    }

    fun Settings(): Map<String, List<SettingRow>>;
}
