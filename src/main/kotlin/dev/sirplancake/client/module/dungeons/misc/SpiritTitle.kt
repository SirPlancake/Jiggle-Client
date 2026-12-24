package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.mixin.HudAccessor;
import dev.sirplancake.client.version.Sounds;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import kotlin.math.ceil;

object SpiritTitle {
    private const val SPAWN_MILLIS: Long = 3500L;
    private const val LATE_MILLIS: Long = 1500L;
    private const val SECOND_MILLIS: Double = 1000.0;
    private const val STAY_TICKS: Int = 10;
    private const val FADE_TICKS: Int = 5;

    private var SpawnsAt: Long = 0L;
    private var OwnTitle: Component? = null;
    private var OwnSubtitle: Component? = null;

    fun Start(Ding: Boolean) {
        SpawnsAt = System.currentTimeMillis() + SPAWN_MILLIS;
        if (Ding) Sounds.Ding();
    }

    fun Tick(Game: Minecraft, Color: Int) {
        if (SpawnsAt == 0L) return;
        val Left: Long = SpawnsAt - System.currentTimeMillis();
        if (Left < -LATE_MILLIS) {
            Stop();
            return;
        }
        val Title: Component = Component.literal("Bear Spawning").withColor(ARGB.transparent(Color));
        val Subtitle: Component = Countdown(Left);
        OwnTitle = Title;
        OwnSubtitle = Subtitle;
        Game.gui.hud.setTimes(0, STAY_TICKS, FADE_TICKS);
        Game.gui.hud.setSubtitle(Subtitle);
        Game.gui.hud.setTitle(Title);
    }

    fun Stop() {
        if (SpawnsAt == 0L) return;
        SpawnsAt = 0L;
        val Game: Minecraft = Minecraft.getInstance();
        val Shown: HudAccessor = Game.gui.hud as HudAccessor;
        if (Shown.Title() === OwnTitle) Shown.SetTitle(null);
        if (Shown.Subtitle() === OwnSubtitle) Shown.SetSubtitle(null);
        Game.gui.hud.resetTitleTimes();
    }

    private fun Countdown(Left: Long): Component {
        val Seconds: Int = ceil(Left / SECOND_MILLIS).toInt();
        if (Seconds <= 0) return Component.literal("Now").withStyle(ChatFormatting.YELLOW).append(Component.literal("!").withStyle(ChatFormatting.GRAY));
        val Unit: String = if (Seconds == 1) " second" else " seconds";
        return Component.literal("In ").withStyle(ChatFormatting.GRAY)
            .append(Component.literal(Seconds.toString() + Unit).withStyle(ChatFormatting.YELLOW))
            .append("!");
    }
}