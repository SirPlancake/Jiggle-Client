package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.hypixel.ActionBar;
import dev.sirplancake.client.version.Widgets;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

object CustomHotbarModule : Module {
    private val REPLACED: List<Identifier> = listOf(VanillaHudElements.HOTBAR, VanillaHudElements.HEALTH_BAR, VanillaHudElements.ARMOR_BAR, VanillaHudElements.FOOD_BAR, VanillaHudElements.AIR_BAR, VanillaHudElements.INFO_BAR, VanillaHudElements.EXPERIENCE_LEVEL);

    override val ID: String = "custom_hotbar";
    override val Name: String = "Custom Hotbar";
    override val Description: String = "Replaces the vanilla hotbar, hearts, hunger and XP bar with dark ones you can move and resize in the GUI editor.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.3.0";
    override var Enabled: Boolean = false;
    val Split: BooleanSetting = BooleanSetting("split", false);
    val Numbers: BooleanSetting = BooleanSetting("numbers", false);
    val Health: BooleanSetting = BooleanSetting("health", true);
    val Mana: BooleanSetting = BooleanSetting("mana", true);
    val Experience: BooleanSetting = BooleanSetting("experience", true);
    val Air: BooleanSetting = BooleanSetting("air", true);
    override val Stored: List<Setting<*>> = listOf(Split, Numbers, Health, Mana, Experience, Air);

    override fun Register() {
        ActionBar.Register();
        for (Part: Identifier in REPLACED) {
            Widgets.HideHUD(Part) {
                Enabled;
            };
        }
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Hotbar" to listOf(
            SettingRows.Toggle("Separate 9th Slot", Split),
            SettingRows.Toggle("Slot Numbers", Numbers)
        ), "Bars" to listOf(
            SettingRows.Toggle("Health", Health),
            SettingRows.Toggle("Mana Or Hunger", Mana),
            SettingRows.Toggle("XP", Experience),
            SettingRows.Toggle("Air", Air)
        ));
    }
}
