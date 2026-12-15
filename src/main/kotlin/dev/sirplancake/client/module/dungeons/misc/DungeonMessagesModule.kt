package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.ChatTarget;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

object DungeonMessagesModule : Module {
    private const val CHECK_TICKS: Int = 5;
    private const val GOOD_SCORE: Int = 270;
    private const val BEST_SCORE: Int = 300;
    private const val MAX_CRYPTS: Int = 5;
    private const val LEAP_START: String = "You have teleported to ";
    private const val LEAP_END: String = "!";
    private const val MELODY_TITLE: String = "click the button on time";
    private const val MELODY_DONE: String = "lime_terracotta";
    private const val MELODY_PARTS: Int = 3;
    private const val MELODY_FINISH_MILLIS: Long = 3000;
    private const val ACTIVATED: String = " activated a terminal!";
    private val MELODY_SLOTS: IntArray = intArrayOf(25, 34);
    private val CODES: Regex = Regex("§.");

    override val ID: String = "dungeon_messages";
    override val Name: String = "Dungeon Messages";
    override val Description: String = "Announces 270 and 300 score, Mimic and Prince deaths, crypts, Melody progress, and who you leaped to.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override var Enabled: Boolean = false;
    private val Score270: BooleanSetting = BooleanSetting("score_270", true);
    private val Score300: BooleanSetting = BooleanSetting("score_300", true);
    private val Mimic: BooleanSetting = BooleanSetting("mimic", true);
    private val Prince: BooleanSetting = BooleanSetting("prince", true);
    private val Crypts: BooleanSetting = BooleanSetting("crypts", true);
    private val Leaps: BooleanSetting = BooleanSetting("leaps", true);
    private val Melody: BooleanSetting = BooleanSetting("melody", true);
    private val SendTo: StringSetting = ChatTarget.Setting();
    override val Stored: List<Setting<*>> = listOf(Score270, Score300, Mimic, Prince, Crypts, Leaps, Melody, SendTo);

    private var Sent270: Boolean = false;
    private var Sent300: Boolean = false;
    private var SaidMimic: Boolean = false;
    private var SaidPrince: Boolean = false;
    private var SaidCrypts: Int = 0;
    private var Ticks: Int = 0;
    private var MelodyScreen: AbstractContainerScreen<*>? = null;
    private var MelodyStage: Int = -1;
    private var MelodySeenAt: Long = 0;
    private var MelodyStartAt: Long = 0;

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
            Switch("Crypts", Crypts),
            Switch("Melody", Melody),
            Switch("Leaps", Leaps)
        ), "Chat" to listOf(
            ChatTarget.Row(SendTo)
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
        CheckMelody(Game);
        if (Ticks++ % CHECK_TICKS != 0) return;
        CheckCrypts();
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

    private fun CheckCrypts() {
        val Killed: Int = minOf(Dungeon.GetCrypts(), MAX_CRYPTS);
        if (Killed <= SaidCrypts) return;
        SaidCrypts = Killed;
        if (Crypts.Value) Send("Killed " + Killed + "/" + MAX_CRYPTS + " Crypts!");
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

    private fun CheckMelody(Game: Minecraft) {
        val Open: AbstractContainerScreen<*>? = Game.gui.screen() as? AbstractContainerScreen<*>;
        if (Open == null || !Open.title.string.replace(CODES, "").lowercase().contains(MELODY_TITLE)) {
            MelodyScreen = null;
            return;
        }
        MelodySeenAt = System.currentTimeMillis();
        if (!Melody.Value) return;
        if (Open !== MelodyScreen) {
            MelodyScreen = Open;
            MelodyStage = -1;
            MelodyStartAt = System.currentTimeMillis();
        }
        for (Index: Int in MelodyStage + 1 until MELODY_SLOTS.size) {
            if (!MelodyDone(Open, MELODY_SLOTS[Index])) continue;
            MelodyStage = Index;
            Send(MelodyProgress(Index + 1));
        }
    }

    private fun MelodyDone(Open: AbstractContainerScreen<*>, Index: Int): Boolean {
        if (Index >= Open.menu.slots.size) return false;
        return BuiltInRegistries.ITEM.getKey(Open.menu.getSlot(Index).item.item).path == MELODY_DONE;
    }

    private fun Hear(Text: String) {
        if (!Enabled) return;
        HearMelody(Text);
        if (!Leaps.Value || !Text.startsWith(LEAP_START) || !Text.endsWith(LEAP_END)) return;
        Send("Leaped to " + Text.removePrefix(LEAP_START).removeSuffix(LEAP_END) + "!");
    }

    private fun HearMelody(Text: String) {
        val Name: String = Minecraft.getInstance().player?.name?.string ?: return;
        if (!Melody.Value || System.currentTimeMillis() - MelodySeenAt > MELODY_FINISH_MILLIS || !Text.startsWith(Name + ACTIVATED)) return;
        MelodySeenAt = 0;
        Send(MelodyProgress(MELODY_PARTS));
    }

    private fun MelodyProgress(Part: Int): String {
        return "Melody (" + Part + "/" + MELODY_PARTS + ") done in " + String.format("%05d", System.currentTimeMillis() - MelodyStartAt) + "ms!";
    }

    private fun Send(Text: String) {
        ChatTarget.Send(SendTo, Text);
    }

    private fun Reset() {
        Sent270 = false;
        Sent300 = false;
        SaidMimic = false;
        SaidPrince = false;
        SaidCrypts = 0;
        Ticks = 0;
        MelodyScreen = null;
        MelodyStage = -1;
    }
}
