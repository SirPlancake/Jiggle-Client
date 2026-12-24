package dev.sirplancake.client.hud.chat;

import com.mojang.blaze3d.platform.Window;
import dev.sirplancake.client.command.ProfileCommand;
import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.chat.GuiMessage;

object ChatMenu {
    private const val ROW: Float = 14.0f;
    private const val PADDING: Float = 3.0f;
    private const val TEXT_INSET: Float = 6.0f;
    private const val RADIUS: Float = 4.0f;
    private const val CAP_HEIGHT: Float = 7.0f;
    private const val COPIED: String = "Copied";
    private val COLOR_CODE: Regex = Regex("§.");

    private class Entry(val Label: String, val Action: () -> Unit);

    private var Entries: List<Entry> = listOf();
    private var Left: Int = 0;
    private var Top: Int = 0;

    fun IsOpen(): Boolean {
        return Entries.isNotEmpty();
    }

    fun Close(): Boolean {
        val Was: Boolean = IsOpen();
        Entries = listOf();
        return Was;
    }

    fun Open(Message: GuiMessage, MouseX: Int, MouseY: Int) {
        val Text: String = COLOR_CODE.replace(ChatStack.Original(Message.content()).string, "").trim();
        val Speaker: String? = ChatChannels.Speaker(Text);
        Entries = buildList {
            add(Entry("Copy Message") {
                Copy(Text);
            });
            if (ChatInput.Searching || ChatChannels.Active() != ChatChannel.ALL) add(Entry("Show in Chat") {
                ChatHUD.Reveal(Message);
            });
            if (Speaker != null) addAll(PlayerEntries(Speaker));
        };
        val Screen: Window = Minecraft.getInstance().window;
        Left = MouseX.coerceIn(0, maxOf(0, Screen.width - Width()));
        Top = (if (MouseY + Height() > Screen.height) MouseY - Height() else MouseY).coerceAtLeast(0);
    }

    fun Click(MouseX: Int, MouseY: Int) {
        val Chosen: Entry? = Entries.getOrNull(RowAt(MouseX, MouseY));
        Close();
        Chosen?.Action?.invoke();
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (!IsOpen()) return;
        val Hovered: Int = RowAt(MouseX, MouseY);
        val Inset: Int = ChatHUD.Scaled(PADDING);
        val Right: Int = Left + Width();
        RenderUtil.RoundedBox(Graphics, Left, Top, Right, Top + Height(), ChatHUD.Scaled(RADIUS), ThemeUtil.HOVER_BORDER, ThemeUtil.CARD);
        Entries.forEachIndexed {
            Index: Int, Item: Entry ->
            val RowTop: Int = Top + Inset + Index * ChatHUD.Scaled(ROW);
            if (Index == Hovered) RenderUtil.RoundedFill(Graphics, Left + Inset, RowTop, Right - Inset, RowTop + ChatHUD.Scaled(ROW), ChatHUD.Scaled(PADDING), ThemeUtil.HOVER_SURFACE);
            RenderUtil.Text(Graphics, Item.Label, Left + ChatHUD.Scaled(TEXT_INSET), RowTop + ChatHUD.Scaled((ROW - CAP_HEIGHT) / 2.0f), if (Index == Hovered) ThemeUtil.FOREGROUND else ThemeUtil.MUTED_FOREGROUND, ChatHUD.Unit());
        };
    }

    private fun PlayerEntries(Name: String): List<Entry> {
        val Actions: MutableList<Entry> = mutableListOf(Entry("Copy Name") {
            Copy(Name);
        });
        if (ChatChannels.Available() && Name != Minecraft.getInstance().user.name) {
            Actions.add(Entry("Message " + Name) {
                ChatInput.EndSearch();
                ChatChannels.Message(Name);
            });
            Actions.add(Entry("Invite to Party") {
                Minecraft.getInstance().player?.connection?.sendCommand("party invite " + Name);
            });
        }
        if (PersonalViewerModule.Enabled) Actions.add(Entry("View Profile") {
            ProfileCommand.Open(Name);
        });
        return Actions;
    }

    private fun Copy(Text: String) {
        Minecraft.getInstance().keyboardHandler.clipboard = Text;
        ChatHUD.Notify(COPIED);
    }

    private fun RowAt(MouseX: Int, MouseY: Int): Int {
        if (MouseX < Left || MouseX >= Left + Width()) return -1;
        return Math.floorDiv(MouseY - Top - ChatHUD.Scaled(PADDING), ChatHUD.Scaled(ROW));
    }

    private fun Width(): Int {
        return ChatHUD.Scaled(TEXT_INSET) * 2 + Entries.maxOf {
            Item: Entry -> RenderUtil.TextWidth(Item.Label, ChatHUD.Unit());
        };
    }

    private fun Height(): Int {
        return Entries.size * ChatHUD.Scaled(ROW) + ChatHUD.Scaled(PADDING) * 2;
    }
}