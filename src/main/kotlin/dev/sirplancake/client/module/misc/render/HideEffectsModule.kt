package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;

object HideEffectsModule : Module {
    override val ID: String = "hide_effects";
    override val Name: String = "Hide Potion UI";
    override val Description: String = "Hides the potion effects shown next to your inventory.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;

    override fun Settings(): Map<String, List<SettingRow>> {
        return mapOf();
    }
}
