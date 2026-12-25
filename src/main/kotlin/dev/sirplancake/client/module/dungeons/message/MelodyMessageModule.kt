package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.util.TitleUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;

object MelodyMessageModule : MessageModule("melody_message", "Melody Message", "Announces your progress through the Melody terminal.", "F7/M7") {
    private const val TITLE: String = "click the button on time";
    private const val DONE: String = "lime_terracotta";
    private const val PARTS: Int = 3;
    private const val FINISH_MILLIS: Long = 3000;
    private const val ACTIVATED: String = " activated a terminal!";
    private val SLOTS: IntArray = intArrayOf(25, 34);

    override val Added: String = "1.0.0";

    private var Current: AbstractContainerScreen<*>? = null;
    private var Stage: Int = -1;
    private var SeenAt: Long = 0;

    override fun Tick(Game: Minecraft) {
        val Open: AbstractContainerScreen<*>? = Game.gui.screen() as? AbstractContainerScreen<*>;
        if (!Enabled || Open == null || !Plain(Open.title.string).lowercase().contains(TITLE)) {
            Current = null;
            return;
        }
        SeenAt = System.currentTimeMillis();
        if (Open !== Current) {
            Current = Open;
            Stage = -1;
        }
        for (Index: Int in Stage + 1 until SLOTS.size) {
            if (!IsDone(Open, SLOTS[Index])) continue;
            Stage = Index;
            Announce(Index + 1);
        }
    }

    override fun Hear(Text: String) {
        val Name: String = Minecraft.getInstance().player?.name?.string ?: return;
        if (System.currentTimeMillis() - SeenAt > FINISH_MILLIS || !Text.startsWith(Name + ACTIVATED)) return;
        SeenAt = 0;
        Announce(PARTS);
    }

    private fun IsDone(Open: AbstractContainerScreen<*>, Index: Int): Boolean {
        if (Index >= Open.menu.slots.size) return false;
        return BuiltInRegistries.ITEM.getKey(Open.menu.getSlot(Index).item.item).path == DONE;
    }

    private fun Announce(Part: Int) {
        Title(Component.literal("Melody").withStyle(ChatFormatting.LIGHT_PURPLE), TitleUtil.Line("Progress is ", Part.toString() + "/" + PARTS));
        Send("Melody (" + Part + "/" + PARTS + ")");
    }
}
