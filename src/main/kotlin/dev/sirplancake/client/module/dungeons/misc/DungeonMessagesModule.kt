package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

object DungeonMessagesModule : Module {
    private const val PREFIX: String = "[JC] ";
    private const val PARTY: String = "pc ";
    private const val CHECK_TICKS: Int = 20;
    private const val GOOD_SCORE: Int = 270;
    private const val BEST_SCORE: Int = 300;
    private const val MAX_CRYPTS: Int = 5;
    private const val LEAP_START: String = "You have teleported to ";
    private const val LEAP_END: String = "!";
    private val CODES: Regex = Regex("§.");

    override val ID: String = "dungeon_messages";
    override val Name: String = "Dungeon Messages";
    override val Description: String = "Announces 270 and 300 score, Mimic and Prince deaths, 5 crypts, and who you leaped to.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Misc";
    override var Enabled: Boolean = false;
    private val Score270: BooleanSetting = BooleanSetting("score_270", true);
    private val Score300: BooleanSetting = BooleanSetting("score_300", true);
    private val Mimic: BooleanSetting = BooleanSetting("mimic", true);
    private val Prince: BooleanSetting = BooleanSetting("prince", true);
    private val Crypts: BooleanSetting = BooleanSetting("crypts", true);
    private val Leaps: BooleanSetting = BooleanSetting("leaps", true);
    private val PartyChat: BooleanSetting = BooleanSetting("party_chat", true);
    override val Stored: List<Setting<*>> = listOf(Score270, Score300, Mimic, Prince, Crypts, Leaps, PartyChat);

    private var Sent270: Boolean = false;
    private var Sent300: Boolean = false;
    private var SaidMimic: Boolean = false;
    private var SaidPrince: Boolean = false;
    private var SaidCrypts: Boolean = false;
    private var Ticks: Int = 0;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, ""));
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Messages" to listOf(
            Switch("270 Score", Score270),
            Switch("300 Score", Score300),
            Switch("Mimic", Mimic),
            Switch("Prince", Prince),
            Switch("5 Crypts", Crypts),
            Switch("Leaps", Leaps)
        ), "Chat" to listOf(
            Switch("Send to Party", PartyChat)
        ));
    }

    private fun Switch(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }

    private fun Tick(Game: Minecraft) {
        if (!Enabled || Game.player == null || !HypixelUtil.IsDungeon()) {
            Reset();
            return;
        }
        Announce();
        if (Ticks++ % CHECK_TICKS != 0) return;
        if (!SaidCrypts && Dungeon.GetCrypts() >= MAX_CRYPTS) {
            SaidCrypts = true;
            if (Crypts.Value) Send("Killed " + MAX_CRYPTS + "/" + MAX_CRYPTS + " Crypts!");
        }
        val Score: Int = Dungeon.GetScore();
        if (Score >= BEST_SCORE && !Sent300) {
            Sent300 = true;
            Sent270 = true;
            if (Score300.Value) Send("Reached 300 score!");
        }
        if (Score >= GOOD_SCORE && !Sent270) {
            Sent270 = true;
            if (Score270.Value) Send("Reached 270 score!");
        }
    }

    private fun Announce() {
        if (DungeonScore.MimicSeen && !SaidMimic) {
            SaidMimic = true;
            if (Mimic.Value) Send("Mimic has died!");
        }
        if (DungeonScore.PrinceSeen && !SaidPrince) {
            SaidPrince = true;
            if (Prince.Value) Send("Prince has died!");
        }
    }

    private fun Hear(Text: String) {
        if (!Enabled || !Leaps.Value || !Text.startsWith(LEAP_START) || !Text.endsWith(LEAP_END)) return;
        Send("Leaped to " + Text.removePrefix(LEAP_START).removeSuffix(LEAP_END) + "!");
    }

    private fun Send(Text: String) {
        val Game: Minecraft = Minecraft.getInstance();
        val Player: LocalPlayer = Game.player ?: return;
        if (PartyChat.Value) {
            Player.connection.sendCommand(PARTY + PREFIX + Text);
            return;
        }
        ChatUtil.Send(Text);
    }

    private fun Reset() {
        Sent270 = false;
        Sent300 = false;
        SaidMimic = false;
        SaidPrince = false;
        SaidCrypts = false;
        Ticks = 0;
    }
}
