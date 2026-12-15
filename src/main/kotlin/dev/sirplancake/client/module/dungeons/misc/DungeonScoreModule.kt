package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;

object DungeonScoreModule : Module {
    override val ID: String = "dungeon_score";
    override val Name: String = "Dungeon Display";
    override val Description: String = "Shows the run's score, crypts, deaths and bonuses on screen. Move it in the GUI editor.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override var Enabled: Boolean = false;
    val ShowScore: BooleanSetting = BooleanSetting("show_score", true);
    val ShowSecrets: BooleanSetting = BooleanSetting("show_secrets", true);
    val ShowCrypts: BooleanSetting = BooleanSetting("show_crypts", true);
    val ShowDeaths: BooleanSetting = BooleanSetting("show_deaths", true);
    val ShowMimic: BooleanSetting = BooleanSetting("show_mimic", true);
    val ShowPrince: BooleanSetting = BooleanSetting("show_prince", true);
    val Shadow: BooleanSetting = BooleanSetting("shadow", true);
    val Background: BooleanSetting = BooleanSetting("background", true);
    val Opacity: IntSetting = IntSetting("background_opacity", 85);
    val Border: BooleanSetting = BooleanSetting("border", true);
    val Padding: IntSetting = IntSetting("padding", 12);
    override val Stored: List<Setting<*>> = listOf(ShowScore, ShowSecrets, ShowCrypts, ShowDeaths, ShowMimic, ShowPrince, Shadow, Background, Opacity, Border, Padding);

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Lines" to listOf(
            Toggle("Score", ShowScore),
            Toggle("Secrets", ShowSecrets),
            Toggle("Crypts", ShowCrypts),
            Toggle("Deaths", ShowDeaths),
            Toggle("Mimic", ShowMimic),
            Toggle("Prince", ShowPrince)
        ), "Display" to listOf(
            Toggle("Text Shadow", Shadow),
            Toggle("Background", Background),
            Slider("Background Opacity", Opacity, 0, 100),
            Toggle("Border", Border),
            Slider("Padding", Padding, 0, 30)
        ));
    }

    private fun Slider(Label: String, Option: IntSetting, Minimum: Int, Maximum: Int): SettingRow {
        return Filling(Label, SliderWidget(Minimum, Maximum, Option.Value.coerceIn(Minimum, Maximum)) {
            Value: Int -> Option.Value = Value;
        }, SliderWidget.HEIGHT);
    }

    private fun Toggle(Label: String, Setting: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Setting.Value) {
            Value: Boolean -> Setting.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }
}
