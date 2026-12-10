package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.ButtonWidget;
import dev.sirplancake.client.screen.widget.CheckboxWidget;
import dev.sirplancake.client.screen.widget.ChipsWidget;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.ConfirmWidget;
import dev.sirplancake.client.screen.widget.IconButtonWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.KeybindWidget;
import dev.sirplancake.client.screen.widget.RadioWidget;
import dev.sirplancake.client.screen.widget.RangeWidget;
import dev.sirplancake.client.screen.widget.SegmentedWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.StepperWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.RenderUtil;
import org.lwjgl.glfw.GLFW;

object DemoRows {
    fun Create(): List<SettingRow> {
        val Primary: ButtonWidget = ButtonWidget("Primary", true) {
        };
        val Outline: ButtonWidget = ButtonWidget("Outline", false) {
        };
        val Segmented: SegmentedWidget = SegmentedWidget(listOf("Low", "Medium", "High"), "Medium");
        val Radio: RadioWidget = RadioWidget(listOf("One", "Two", "Three"), "One");
        val Chips: ChipsWidget = ChipsWidget(listOf("Mage", "Tank", "Healer"), setOf("Mage"));
        val Confirm: ConfirmWidget = ConfirmWidget("Reset", "Reset settings?", "This puts everything back to default.") {
        };
        val Hinted: ButtonWidget = ButtonWidget("Hover me", false) {
        };
        Hinted.Hint = "This is a tooltip";
        return listOf(
            Fixed("Switch", SwitchWidget(true) {
                _: Boolean ->
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            Fixed("Checkbox", CheckboxWidget(true), CheckboxWidget.SIZE, CheckboxWidget.SIZE),
            SettingRow("Button", Primary, ButtonWidget.HEIGHT, Primary::FittingWidth),
            SettingRow("Outline Button", Outline, ButtonWidget.HEIGHT, Outline::FittingWidth),
            Fixed("Icon Button", IconButtonWidget(IconButtonWidget.Icon.GEAR), IconButtonWidget.SIZE, IconButtonWidget.SIZE),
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
            Fixed("Color Picker", ColorWidget(0xCC71717A.toInt()) {
                _: Int ->
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Dropdown", SelectWidget(listOf("First", "Second", "Third"), setOf("First")), SelectWidget.WIDTH, SelectWidget.HEIGHT),
            Fixed("Multi Select", SelectWidget(listOf("Mage", "Tank", "Healer", "Archer"), setOf("Mage", "Tank"), true), SelectWidget.WIDTH, SelectWidget.HEIGHT),
            SettingRow("Confirm Dialog", Confirm, ButtonWidget.HEIGHT, Confirm::FittingWidth),
            SettingRow("Tooltip", Hinted, ButtonWidget.HEIGHT, Hinted::FittingWidth),
            SettingRow("Segmented", Segmented, SegmentedWidget.HEIGHT, Segmented::FittingWidth),
            SettingRow("Radio Buttons", Radio, RadioWidget.HEIGHT, Radio::FittingWidth),
            SettingRow("Chips", Chips, ChipsWidget.HEIGHT, Chips::FittingWidth),
            Fixed("Keybind", KeybindWidget(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_R)), KeybindWidget.WIDTH, KeybindWidget.HEIGHT)
        );
    }

    private fun Fixed(Label: String, Control: BaseWidget, Width: Int, Height: Int): SettingRow {
        return SettingRow(Label, Control, Height) {
            RenderUtil.ScalePixels(Width);
        };
    }

    private fun Filling(Label: String, Control: BaseWidget, Height: Int): SettingRow {
        return SettingRow(Label, Control, Height, null);
    }
}
