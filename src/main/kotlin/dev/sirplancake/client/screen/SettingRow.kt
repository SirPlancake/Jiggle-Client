package dev.sirplancake.client.screen;

import dev.sirplancake.client.screen.widget.BaseWidget;

class SettingRow(val Label: String, val Control: BaseWidget, val Height: Int, val Width: (() -> Int)?) {
    var Bounds: Box = Box(0, 0, 0, 0);
}
