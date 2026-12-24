package dev.sirplancake.client.update;

import dev.sirplancake.client.util.ChatUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

object UpdateReminder {
    private const val COMMAND: String = "/jc update";
    private const val WAIT_TICKS: Int = 60;
    private var Ticks: Int = 0;
    private var Sent: Boolean = false;

    fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> if (!Sent) Tick(Game);
        };
    }

    private fun Tick(Game: Minecraft) {
        if (Game.player == null || Game.singleplayerServer != null) {
            Ticks = 0;
            return;
        }
        if (Ticks < WAIT_TICKS) {
            Ticks++;
            return;
        }
        val Found: String = VersionChecker.Newer() ?: return;
        if (Updater.Downloaded(Found)) return;
        Sent = true;
        Announce(Found);
    }

    private fun Announce(Found: String) {
        ChatUtil.Send(Component.literal("A new update is available: ")
            .append(Component.literal("v" + VersionChecker.Installed()).withStyle(ChatFormatting.RED))
            .append(Component.literal(" -> ").withStyle(ChatFormatting.GRAY))
            .append(Component.literal("v" + Found + "!").withStyle(ChatFormatting.GREEN)));
        ChatUtil.Send(Component.literal("You can run ").append(Command()).append(" to update."));
    }

    private fun Command(): MutableComponent {
        return Component.literal(COMMAND).withStyle {
            Look: Style -> Look.withColor(ChatFormatting.YELLOW).withClickEvent(ClickEvent.SuggestCommand(COMMAND)).withHoverEvent(HoverEvent.ShowText(Component.literal("Click to put it in chat.")));
        };
    }
}