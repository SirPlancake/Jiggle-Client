package dev.sirplancake.client.hud.chat;

import dev.sirplancake.client.module.misc.render.CustomChatModule;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

object ChatStack {
    private const val COUNTER_MARK: String = "";

    private var Repeated: String = "";
    private var Shown: String = "";
    private var Count: Int = 1;

    @JvmStatic
    fun Merge(Content: Component, Messages: MutableList<GuiMessage>, Lines: MutableList<GuiMessage.Line>, Scroll: Int): Component {
        val Text: String = Content.string;
        val Newest: GuiMessage? = Messages.firstOrNull();
        val Same: Boolean = Newest != null && Text == Repeated && Newest.content().string == Shown;
        if (!CustomChatModule.Enabled || !CustomChatModule.Stack.Value || Scroll > 0 || !Same || !Text.any(Char::isLetterOrDigit)) {
            Repeated = Text;
            Shown = Text;
            Count = 1;
            return Content;
        }
        Messages.removeFirst();
        Lines.removeIf {
            Line: GuiMessage.Line -> Line.parent() === Newest;
        };
        Count++;
        val Stacked: Component = Component.empty().append(Content).append(Component.literal(" (x" + Count + ")").withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY).withInsertion(COUNTER_MARK)));
        Shown = Stacked.string;
        return Stacked;
    }

    fun Original(Content: Component): Component {
        val Parts: List<Component> = Content.siblings;
        return if (Parts.size == 2 && Parts.last().style.insertion == COUNTER_MARK) Parts.first() else Content;
    }
}