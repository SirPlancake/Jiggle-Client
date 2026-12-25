package dev.sirplancake.client.module.misc.automation;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.HypixelUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

object AutoTipModule : Module {
    private const val COMMAND: String = "tip all";
    private const val SHORTEST_MINUTES: Int = 5;
    private const val LONGEST_MINUTES: Int = 60;
    private const val MILLIS_PER_MINUTE: Long = 60_000L;
    private const val ANSWER_MILLIS: Long = 5_000L;
    private const val JOIN_TICKS: Int = 200;
    private val TIPPED: Regex = Regex("^You (?:\\(anonymously\\) )?tipped .+");
    private val NOBODY: List<String> = listOf(
        "You already tipped everyone that has boosters active",
        "No one has a network booster active right now!",
        "You've already tipped someone in the past hour in",
        "Slow down! You can only use /tip every few seconds."
    );

    override val ID: String = "auto_tip";
    override val Name: String = "Auto Tip";
    override val Description: String = "Sends /tip all every few minutes to tip everyone with an active booster, which gives you Hypixel experience and coins in their games.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Automation";
    override val Added: String = "1.1.0";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val Minutes: IntSetting = IntSetting("minutes", 15, SHORTEST_MINUTES..LONGEST_MINUTES);
    private val HideResult: BooleanSetting = BooleanSetting("hide_result", false);
    override val Stored: List<Setting<*>> = listOf(Minutes, HideResult);

    private var SentAt: Long = 0L;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.ALLOW_GAME.register {
            Message: Component, Overlay: Boolean -> Overlay || !Hides(HypixelUtil.Clean(Message.string));
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Tipping" to listOf(
            SettingRows.Slider("Every (Minutes)", Minutes, SHORTEST_MINUTES, LONGEST_MINUTES),
            SettingRows.Toggle("Hide Result In Chat", HideResult)
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Player: LocalPlayer = Game.player ?: return;
        val Now: Long = System.currentTimeMillis();
        if (!Enabled || Player.tickCount < JOIN_TICKS || Now - SentAt < Minutes.Value * MILLIS_PER_MINUTE || !HypixelUtil.IsHypixel()) return;
        SentAt = Now;
        Player.connection.sendCommand(COMMAND);
    }

    private fun Hides(Text: String): Boolean {
        if (!Enabled || System.currentTimeMillis() - SentAt > ANSWER_MILLIS) return false;
        return NOBODY.any(Text::startsWith) || HideResult.Value && TIPPED.matches(Text);
    }
}