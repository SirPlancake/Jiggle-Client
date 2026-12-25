package dev.sirplancake.client.screen;

import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.HintIconWidget;
import dev.sirplancake.client.util.RenderUtil;

class SettingRow(val Label: String, val Control: BaseWidget, val Height: Int, val Width: (() -> Int)?) {
    companion object {
        fun Fixed(Label: String, Control: BaseWidget, Width: Int, Height: Int): SettingRow {
            return SettingRow(Label, Control, Height) {
                RenderUtil.ScalePixels(Width);
            };
        }

        fun Filling(Label: String, Control: BaseWidget, Height: Int): SettingRow {
            return SettingRow(Label, Control, Height, null);
        }
    }

    var Bounds: Box = Box(0, 0, 0, 0);
    var Icons: List<HintIconWidget> = listOf();

    fun Danger(): SettingRow {
        Icons = listOf(HintIconWidget.Danger());
        return this;
    }
}
