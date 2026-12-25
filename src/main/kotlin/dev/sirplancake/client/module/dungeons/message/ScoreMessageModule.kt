package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.TitleUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

object ScoreMessageModule : MessageModule("score_message", "Score Message", "Announces when the run reaches 270 and 300 score.", TitleOn = true) {
    private const val CHECK_TICKS: Int = 5;
    private const val GOOD_SCORE: Int = 270;
    private const val BEST_SCORE: Int = 300;
    private const val STEADY_CHECKS: Int = 4;

    override val Added: String = "1.0.0";
    private val Score270: BooleanSetting = BooleanSetting("score_270", true);
    private val Score300: BooleanSetting = BooleanSetting("score_300", true);
    override val Stored: List<Setting<*>> = listOf(Score270, Score300, ShowTitle, SendChat, SendTo);

    private var Reached: Int = 0;
    private var Run: Int = 0;
    private val Recent: ArrayDeque<Int> = ArrayDeque();

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Scores" to listOf(
            Switch("270 Score", Score270),
            Switch("300 Score", Score300)
        )) + super.Settings();
    }

    private fun Switch(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }

    override fun Tick(Game: Minecraft) {
        val Player: LocalPlayer? = Game.player;
        if (Player != null && Player.tickCount % CHECK_TICKS != 0) return;
        if (!Enabled || Player == null || !DungeonScore.InRun()) {
            Recent.clear();
            return;
        }
        if (Run != DungeonScore.Run) {
            Reached = 0;
            Recent.clear();
        }
        Run = DungeonScore.Run;
        Recent.addLast(Dungeon.GetScore());
        if (Recent.size > STEADY_CHECKS) Recent.removeFirst();
        if (Recent.size < STEADY_CHECKS) return;
        val Score: Int = Recent.min();
        val Goal: Int = when {
            Score >= BEST_SCORE && Score300.Value -> BEST_SCORE;
            Score >= GOOD_SCORE && Score270.Value -> GOOD_SCORE;
            else -> return;
        };
        if (Goal <= Reached) return;
        Reached = Goal;
        val Rank: String = if (Goal == BEST_SCORE) "S+" else "S";
        Title(Component.literal("Score Reached").withStyle(ChatFormatting.GREEN), TitleUtil.Line("Dungeon score is ", Goal.toString() + " (" + Rank + ")", Color = ChatFormatting.LIGHT_PURPLE));
        Send("Reached " + Goal + " score!", true);
    }
}