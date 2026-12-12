package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ButtonWidget;
import dev.sirplancake.client.screen.widget.CheckboxWidget;
import dev.sirplancake.client.screen.widget.ChipsWidget;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.ConfirmWidget;
import dev.sirplancake.client.screen.widget.IconButtonWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.KeybindWidget;
import dev.sirplancake.client.screen.widget.ModuleWidget;
import dev.sirplancake.client.screen.widget.RadioWidget;
import dev.sirplancake.client.screen.widget.RangeWidget;
import dev.sirplancake.client.screen.widget.SegmentedWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.StepperWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import org.lwjgl.glfw.GLFW;

object DemoRows {
    private const val MODULE_COLUMNS: Int = 2;
    private val MODULES: List<String> = listOf("Score Display", "Secret Counter", "Blessing Tracker", "Run Splits", "Boss Tracker", "Slayer XP", "RNG Meter", "Drop Alerts", "Chat Filter", "Cooldown HUD", "Mana Bar", "Coordinates", "Party Finder", "Ready Alert", "Death Counter", "Puzzle Tracker", "Mob Health", "Quest Tracker", "Bestiary Progress", "Pet Display", "Bazaar Prices", "Item Rarity", "Damage Splash", "Ability Timer", "FPS Display", "Ping Display", "Clock", "Day Counter", "Party Commands", "Chat Highlights");

    fun Create(Open: (SettingsPage) -> Unit): Map<String, WidgetList> {
        return linkedMapOf("Buttons" to WidgetList(Buttons()), "Inputs" to WidgetList(Inputs()), "Pickers" to WidgetList(Pickers()), "Subsettings" to WidgetList(Subsettings(Open), MODULE_COLUMNS, true));
    }

    private fun Buttons(): List<SettingRow> {
        val Primary: ButtonWidget = ButtonWidget("Primary", true) {
        };
        val Outline: ButtonWidget = ButtonWidget("Outline", false) {
        };
        val Confirm: ConfirmWidget = ConfirmWidget("Reset", "Reset settings?", "This puts everything back to default.") {
        };
        val Hinted: ButtonWidget = ButtonWidget("Hover me", false) {
        };
        Hinted.Hint = "This is a tooltip";
        return listOf(
            SettingRow("Button", Primary, ButtonWidget.HEIGHT, Primary::FittingWidth),
            SettingRow("Outline Button", Outline, ButtonWidget.HEIGHT, Outline::FittingWidth),
            Fixed("Icon Button", IconButtonWidget(IconButtonWidget.Icon.GEAR), IconButtonWidget.SIZE, IconButtonWidget.SIZE),
            SettingRow("Confirm Dialog", Confirm, ButtonWidget.HEIGHT, Confirm::FittingWidth),
            SettingRow("Tooltip", Hinted, ButtonWidget.HEIGHT, Hinted::FittingWidth)
        );
    }

    private fun Inputs(): List<SettingRow> {
        return listOf(
            Fixed("Switch", SwitchWidget(true) {
                _: Boolean ->
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            Fixed("Checkbox", CheckboxWidget(true), CheckboxWidget.SIZE, CheckboxWidget.SIZE),
            Fixed("Text Input", InputWidget("Jiggle", 16, {
                _: Char -> true;
            }, {
                _: String ->
            }), 180, 36),
            Filling("Slider", SliderWidget(0, 100, 60) {
                _: Int ->
            }, SliderWidget.HEIGHT),
            Filling("Range", RangeWidget(0, 100, 25, 75), RangeWidget.HEIGHT),
            Fixed("Stepper", StepperWidget(0, 20, 5), StepperWidget.WIDTH, StepperWidget.HEIGHT),
            Fixed("Keybind", KeybindWidget(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R)), KeybindWidget.WIDTH, KeybindWidget.HEIGHT)
        );
    }

    private fun Pickers(): List<SettingRow> {
        val Segmented: SegmentedWidget = SegmentedWidget(listOf("Low", "Medium", "High"), "Medium");
        val Radio: RadioWidget = RadioWidget(listOf("One", "Two", "Three"), "One");
        val Chips: ChipsWidget = ChipsWidget(listOf("Mage", "Tank", "Healer"), setOf("Mage"));
        return listOf(
            Fixed("Color Picker", ColorWidget(0xCC71717A.toInt()) {
                _: Int ->
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Dropdown", SelectWidget(listOf("First", "Second", "Third"), setOf("First")), SelectWidget.WIDTH, SelectWidget.HEIGHT),
            Fixed("Multi Select", SelectWidget(listOf("Mage", "Tank", "Healer", "Archer"), setOf("Mage", "Tank"), true), SelectWidget.WIDTH, SelectWidget.HEIGHT),
            SettingRow("Segmented", Segmented, SegmentedWidget.HEIGHT, Segmented::FittingWidth),
            SettingRow("Radio Buttons", Radio, RadioWidget.HEIGHT, Radio::FittingWidth),
            SettingRow("Chips", Chips, ChipsWidget.HEIGHT, Chips::FittingWidth)
        );
    }

    private fun Subsettings(Open: (SettingsPage) -> Unit): List<SettingRow> {
        return MODULES.mapIndexed {
            Index: Int, Name: String ->
            Fixed(Name, ModuleWidget(Index % 3 != 2) {
                Open(SettingsPage(Name, TestSettings()));
            }, ModuleWidget.WIDTH, ModuleWidget.HEIGHT);
        };
    }

    private fun TestSettings(): Map<String, List<SettingRow>> {
        return linkedMapOf("General" to GeneralSettings(), "Appearance" to AppearanceSettings());
    }

    private fun GeneralSettings(): List<SettingRow> {
        return listOf(
            Fixed("Show Background", SwitchWidget(true) {
                _: Boolean ->
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            Fixed("Hide in Menus", CheckboxWidget(false), CheckboxWidget.SIZE, CheckboxWidget.SIZE),
            Fixed("Alignment", SelectWidget(listOf("Left", "Center", "Right"), setOf("Left")), SelectWidget.WIDTH, SelectWidget.HEIGHT),
            Fixed("Update Rate", StepperWidget(1, 20, 5), StepperWidget.WIDTH, StepperWidget.HEIGHT),
            Fixed("Toggle Key", KeybindWidget(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_H)), KeybindWidget.WIDTH, KeybindWidget.HEIGHT)
        );
    }

    private fun AppearanceSettings(): List<SettingRow> {
        return listOf(
            Fixed("Text Color", ColorWidget(0xFFFFFFFF.toInt()) {
                _: Int ->
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Background", ColorWidget(0x80000000.toInt()) {
                _: Int ->
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Filling("Scale", SliderWidget(50, 200, 100) {
                _: Int ->
            }, SliderWidget.HEIGHT),
            Filling("Opacity", SliderWidget(0, 100, 80) {
                _: Int ->
            }, SliderWidget.HEIGHT),
            Fixed("Text Shadow", SwitchWidget(true) {
                _: Boolean ->
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT)
        );
    }
}
