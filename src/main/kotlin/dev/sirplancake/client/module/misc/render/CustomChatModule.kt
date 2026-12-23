package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;

object CustomChatModule : Module {
    const val MIN_WIDTH: Int = 120;
    const val MAX_WIDTH: Int = 600;
    const val MIN_LINES: Int = 3;
    const val MAX_LINES: Int = 40;
    private const val MIN_SIZE: Int = 50;
    private const val MAX_SIZE: Int = 200;
    private const val SHORTEST_TIME: Int = 3;
    private const val LONGEST_TIME: Int = 60;

    override val ID: String = "custom_chat";
    override val Name: String = "Custom Chat";
    override val Description: String = "Replaces the vanilla chat with a cleaner one you can move and resize in the GUI editor.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override var Enabled: Boolean = false;
    val TextSize: IntSetting = IntSetting("text_size", 65);
    val Width: IntSetting = IntSetting("width", 320);
    val OpenLines: IntSetting = IntSetting("open_lines", 16);
    val ClosedLines: IntSetting = IntSetting("closed_lines", 9);
    val Seconds: IntSetting = IntSetting("seconds", 10);
    val Background: IntSetting = IntSetting("background", 0xBF09090B.toInt());
    val Accent: IntSetting = IntSetting("accent", 0xFFA855F7.toInt());
    val Animations: BooleanSetting = BooleanSetting("animations", true);
    val Highlight: BooleanSetting = BooleanSetting("highlight", true);
    val Stack: BooleanSetting = BooleanSetting("stack", true);
    override val Stored: List<Setting<*>> = listOf(TextSize, Width, OpenLines, ClosedLines, Seconds, Background, Accent, Animations, Highlight, Stack);

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Size" to listOf(
            SettingRows.Slider("Text Size", TextSize, MIN_SIZE, MAX_SIZE),
            SettingRows.Slider("Width", Width, MIN_WIDTH, MAX_WIDTH),
            SettingRows.Slider("Lines Open", OpenLines, MIN_LINES, MAX_LINES),
            SettingRows.Slider("Lines Closed", ClosedLines, MIN_LINES, MAX_LINES),
            SettingRows.Slider("Seconds Shown", Seconds, SHORTEST_TIME, LONGEST_TIME)
        ), "Look" to listOf(
            SettingRows.Color("Background", Background),
            SettingRows.Color("Accent", Accent),
            SettingRows.Toggle("Animations", Animations),
            SettingRows.Toggle("Highlight Hovered", Highlight),
            SettingRows.Toggle("Stack Repeats", Stack)
        ));
    }
}