package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.hud.chat.ChatHistory;
import dev.sirplancake.client.hud.chat.ChatPeek;
import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;

object CustomChatModule : Module {
    const val MIN_WIDTH: Int = 120;
    const val MAX_WIDTH: Int = 600;
    const val MIN_LINES: Int = 3;
    const val MAX_LINES: Int = 40;
    const val MIN_SIZE: Int = 50;
    const val MAX_SIZE: Int = 200;
    private const val SHORTEST_TIME: Int = 3;
    private const val LONGEST_TIME: Int = 60;
    private const val LEAST_HISTORY: Int = 100;
    private const val MOST_HISTORY: Int = 3000;

    override val ID: String = "custom_chat";
    override val Name: String = "Custom Chat";
    override val Description: String = "Replaces the vanilla chat with a cleaner one you can move and resize in the GUI editor. Chat Peek shows all of it while you hold a key.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.4";
    override var Enabled: Boolean = false;
    val TextSize: IntSetting = IntSetting("text_size", 60, MIN_SIZE..MAX_SIZE);
    val Width: IntSetting = IntSetting("width", 349, MIN_WIDTH..MAX_WIDTH);
    val OpenLines: IntSetting = IntSetting("open_lines", 12, MIN_LINES..MAX_LINES);
    val ClosedLines: IntSetting = IntSetting("closed_lines", 15, MIN_LINES..MAX_LINES);
    val Seconds: IntSetting = IntSetting("seconds", 10, SHORTEST_TIME..LONGEST_TIME);
    val History: IntSetting = IntSetting("history", 1000, LEAST_HISTORY..MOST_HISTORY);
    val Background: IntSetting = IntSetting("background", 0xBF09090B.toInt());
    val Accent: IntSetting = IntSetting("accent", 0xFFA855F7.toInt());
    val Tabs: BooleanSetting = BooleanSetting("tabs", true);
    val Peek: BooleanSetting = BooleanSetting("peek", true);
    val KeepHistory: BooleanSetting = BooleanSetting("keep_history", true);
    val Animations: BooleanSetting = BooleanSetting("animations", true);
    val Highlight: BooleanSetting = BooleanSetting("highlight", true);
    val Stack: BooleanSetting = BooleanSetting("stack", true);
    val HideAbilities: BooleanSetting = BooleanSetting("hide_abilities", false);
    val HideAutopet: BooleanSetting = BooleanSetting("hide_autopet", false);
    val HideCombos: BooleanSetting = BooleanSetting("hide_combos", false);
    val HideSacks: BooleanSetting = BooleanSetting("hide_sacks", false);
    val HideStash: BooleanSetting = BooleanSetting("hide_stash", false);
    val HideLobby: BooleanSetting = BooleanSetting("hide_lobby", false);
    override val Stored: List<Setting<*>> = listOf(TextSize, Width, OpenLines, ClosedLines, Seconds, History, Background, Accent, Tabs, Peek, KeepHistory, Animations, Highlight, Stack, HideAbilities, HideAutopet, HideCombos, HideSacks, HideStash, HideLobby);

    override fun Register() {
        ChatHistory.Register();
        ChatPeek.Register();
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Look" to listOf(
            SettingRows.Toggle("Channel Tabs", Tabs),
            SettingRows.Toggle("Animations", Animations),
            SettingRows.Toggle("Highlight Hovered", Highlight),
            SettingRows.Slider("Text Size", TextSize, MIN_SIZE, MAX_SIZE),
            SettingRows.Slider("Width", Width, MIN_WIDTH, MAX_WIDTH),
            SettingRows.Slider("Lines Open", OpenLines, MIN_LINES, MAX_LINES),
            SettingRows.Slider("Lines Closed", ClosedLines, MIN_LINES, MAX_LINES),
            SettingRows.Slider("Seconds Shown", Seconds, SHORTEST_TIME, LONGEST_TIME),
            SettingRows.Color("Background", Background),
            SettingRows.Color("Accent", Accent)
        ), "Messages" to listOf(
            SettingRows.Toggle("Chat Peek (" + JiggleKeys.PEEK_CHAT.translatedKeyMessage.string + ")", Peek),
            SettingRows.Toggle("Save History", KeepHistory),
            SettingRows.Toggle("Stack Repeats", Stack),
            SettingRows.Toggle("Hide Ability Spam", HideAbilities),
            SettingRows.Toggle("Hide Autopet", HideAutopet),
            SettingRows.Toggle("Hide Kill Combos", HideCombos),
            SettingRows.Toggle("Hide Sacks", HideSacks),
            SettingRows.Toggle("Hide Stash Reminders", HideStash),
            SettingRows.Toggle("Hide Lobby Messages", HideLobby),
            SettingRows.Slider("Messages Kept", History, LEAST_HISTORY, MOST_HISTORY)
        ));
    }
}