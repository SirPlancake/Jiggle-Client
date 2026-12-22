package dev.sirplancake.client.screen;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;

object SettingRows {
    fun Toggle(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }

    fun Color(Label: String, Option: IntSetting): SettingRow {
        return Fixed(Label, ColorWidget(Option.Value) {
            Value: Int -> Option.Value = Value;
        }, ColorWidget.WIDTH, ColorWidget.HEIGHT);
    }

    fun Slider(Label: String, Option: IntSetting, Minimum: Int, Maximum: Int): SettingRow {
        return Filling(Label, SliderWidget(Minimum, Maximum, Option.Value.coerceIn(Minimum, Maximum)) {
            Value: Int -> Option.Value = Value;
        }, SliderWidget.HEIGHT);
    }

    fun Choice(Label: String, Option: StringSetting, Choices: List<String>): SettingRow {
        val Current: String = if (Option.Value in Choices) Option.Value else Choices.first();
        return SettingRow(Label, SelectWidget(Choices, setOf(Current)) {
            Chosen: Set<String> -> Chosen.firstOrNull()?.let {
                Value: String -> Option.Value = Value;
            };
        }, SelectWidget.HEIGHT) {
            SelectWidget.FitWidth(Choices);
        };
    }
}
