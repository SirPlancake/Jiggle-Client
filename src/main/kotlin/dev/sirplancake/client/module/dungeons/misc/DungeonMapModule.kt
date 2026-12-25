package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.hypixel.map.DungeonMap;

object DungeonMapModule : Module {
    const val OFF: String = "Off";
    const val SPECIAL: String = "Special";
    const val ALL: String = "All";
    private const val MAX_OPACITY: Int = 100;
    private val LABELS: List<String> = listOf(OFF, SPECIAL, ALL);

    override val ID: String = "dungeon_map";
    override val Name: String = "Dungeon Map";
    override val Description: String = "Shows the whole dungeon, the blood route, secrets, your team and the score.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    val FullMap: BooleanSetting = BooleanSetting("full_map", false);
    val BloodRoute: BooleanSetting = BooleanSetting("blood_route", true);
    val RouteColor: IntSetting = IntSetting("route_color", 0xFFFF5555.toInt());
    val HideRoute: BooleanSetting = BooleanSetting("hide_route", true);
    val Names: StringSetting = StringSetting("room_names", SPECIAL);
    val Heads: BooleanSetting = BooleanSetting("heads", true);
    val ScoreCard: BooleanSetting = BooleanSetting("score_card", true);
    val Background: BooleanSetting = BooleanSetting("background", true);
    val Opacity: IntSetting = IntSetting("background_opacity", 85);
    val Border: BooleanSetting = BooleanSetting("border", true);
    override val Stored: List<Setting<*>> = listOf(FullMap, BloodRoute, RouteColor, HideRoute, Names, Heads, ScoreCard, Background, Opacity, Border);

    override fun Register() {
        DungeonMap.Register();
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        val Current: String = if (Names.Value in LABELS) Names.Value else SPECIAL;
        return linkedMapOf("Map" to listOf(
            Toggle("Full Map", FullMap).Danger(),
            Toggle("Blood Route", BloodRoute),
            Fixed("Route Color", ColorWidget(RouteColor.Value) {
                Value: Int -> RouteColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Toggle("Hide Route After Blood", HideRoute),
            Fixed("Room Names", SelectWidget(LABELS, setOf(Current)) {
                Chosen: Set<String> -> Chosen.firstOrNull()?.let {
                    Value: String -> Names.Value = Value;
                };
            }, SelectWidget.WIDTH, SelectWidget.HEIGHT),
            Toggle("Player Heads", Heads)
        ), "Display" to listOf(
            Toggle("Score Card", ScoreCard),
            Toggle("Background", Background),
            Filling("Opacity", SliderWidget(0, MAX_OPACITY, Opacity.Value.coerceIn(0, MAX_OPACITY)) {
                Value: Int -> Opacity.Value = Value;
            }, SliderWidget.HEIGHT),
            Toggle("Border", Border)
        ));
    }

    private fun Toggle(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }
}
