package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.mixin.HudAccessor;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.HypixelUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

object LagDetectorModule : Module {
    private const val TITLE: String = "Title";
    private const val ACTION_BAR: String = "Action Bar";
    private const val CHAT: String = "Chat";
    private const val SHORTEST_DELAY: Int = 200;
    private const val LONGEST_DELAY: Int = 5000;
    private const val GIVE_UP_MILLIS: Long = 120_000L;
    private const val STEADY_GAP: Long = 250L;
    private const val SWITCH_MILLIS: Long = 10_000L;
    private const val STAY_TICKS: Int = 20;
    private const val FADE_TICKS: Int = 5;
    private const val SENDING: String = "Sending to server ";
    private val STYLES: List<String> = listOf(TITLE, ACTION_BAR, CHAT);

    override val ID: String = "lag_detector";
    override val Name: String = "Lag Detector";
    override val Description: String = "Shows when the server stops responding and for how long.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Other";
    override var Enabled: Boolean = false;
    private val Style: StringSetting = StringSetting("style", TITLE);
    private val Delay: IntSetting = IntSetting("delay", 300);
    override val Stored: List<Setting<*>> = listOf(Style, Delay);

    private var PingAt: Long = 0L;
    private var PingGap: Long = Long.MAX_VALUE;
    private var LastLevel: ClientLevel? = null;
    private var JoinedAt: Long = 0L;
    private var SwitchedAt: Long = 0L;
    private var Showing: String? = null;
    private var OwnTitle: Component? = null;
    private var OwnText: Component? = null;

    @JvmStatic
    fun OnPing() {
        val Now: Long = System.currentTimeMillis();
        PingGap = Now - PingAt;
        PingAt = Now;
    }

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay && Message.string.startsWith(SENDING)) SwitchedAt = System.currentTimeMillis();
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Warning" to listOf(
            SettingRows.Choice("Show As", Style, STYLES),
            SettingRows.Slider("Delay (ms)", Delay, SHORTEST_DELAY, LONGEST_DELAY)
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Now: Long = System.currentTimeMillis();
        if (Game.level !== LastLevel) {
            LastLevel = Game.level;
            JoinedAt = Now;
            SwitchedAt = 0L;
        }
        val Silent: Long = Now - PingAt;
        val Timed: Boolean = PingAt > JoinedAt && PingGap <= STEADY_GAP && Now - SwitchedAt > SWITCH_MILLIS;
        val Lagging: Boolean = Enabled && Timed && Silent >= Delay.Value && Silent < GIVE_UP_MILLIS && Game.level != null && HypixelUtil.IsHypixel() && !HypixelUtil.IsLimbo();
        if (Showing != null && (!Lagging || Showing != Style.Value)) Hide(Game);
        if (Lagging) Show(Game, Silent);
    }

    private fun Show(Game: Minecraft, Silent: Long) {
        val First: Boolean = Showing == null;
        Showing = Style.Value;
        when (Style.Value) {
            CHAT -> if (First) ChatUtil.Send("The server has stopped responding.");
            ACTION_BAR -> ShowActionBar(Game, Text(Silent));
            else -> ShowTitle(Game, Text(Silent));
        };
    }

    private fun ShowActionBar(Game: Minecraft, Text: Component) {
        OwnText = Text;
        Game.gui.hud.setOverlayMessage(Text, false);
    }

    private fun ShowTitle(Game: Minecraft, Text: Component) {
        val Title: Component = Component.literal("Lag Detected").withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        OwnTitle = Title;
        OwnText = Text;
        Game.gui.hud.setTimes(0, STAY_TICKS, FADE_TICKS);
        Game.gui.hud.setSubtitle(Text);
        Game.gui.hud.setTitle(Title);
        Game.gui.hud.resetTitleTimes();
    }

    private fun Text(Silent: Long): MutableComponent {
        return Component.literal("No response for ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(Silent.toString() + "ms").withStyle(ChatFormatting.RED))
            .append(Component.literal("!").withStyle(ChatFormatting.GRAY));
    }

    private fun Hide(Game: Minecraft) {
        val Shown: HudAccessor = Game.gui.hud as HudAccessor;
        when (Showing) {
            CHAT -> Unit;
            ACTION_BAR -> if (Shown.ActionBar() === OwnText) Game.gui.hud.setOverlayMessage(Component.empty(), false);
            else -> {
                if (Shown.Title() === OwnTitle) Shown.SetTitle(null);
                if (Shown.Subtitle() === OwnText) Shown.SetSubtitle(null);
            }
        };
        Showing = null;
    }
}
