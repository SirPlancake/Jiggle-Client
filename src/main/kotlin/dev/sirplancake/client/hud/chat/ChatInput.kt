package dev.sirplancake.client.hud.chat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import kotlin.math.roundToInt;

object ChatInput {
    private const val LONGEST: Int = 256;
    private const val VANILLA_BOTTOM: Int = 12;
    private const val SUGGESTION_SPACE: Int = 126;
    private const val COMMAND: String = "/";

    private var Box: EditBox? = null;
    private var Draft: String = "";
    private var Scale: Float = 1.0f;
    private var Rise: Int = 0;
    var Searching: Boolean = false
        private set;

    @JvmStatic
    fun Attach(Opened: EditBox) {
        Box = Opened;
    }

    @JvmStatic
    fun Detach() {
        EndSearch();
        ChatMenu.Close();
        Box = null;
    }

    fun IsOpen(): Boolean {
        return Minecraft.getInstance().gui.screen() is ChatScreen;
    }

    fun HasDraft(): Boolean {
        return IsOpen() && Text().isNotEmpty();
    }

    fun Text(): String {
        return Box?.value ?: "";
    }

    fun Query(): String {
        return if (Searching) Text().trim() else "";
    }

    fun ToggleSearch() {
        if (Searching) {
            EndSearch();
            return;
        }
        val Field: EditBox = Box ?: return;
        Draft = Field.value;
        Searching = true;
        Field.setMaxLength(LONGEST);
        Field.value = "";
    }

    @JvmStatic
    fun EndSearch() {
        if (!Searching) return;
        Searching = false;
        Box?.value = Draft;
    }

    @JvmStatic
    fun Press(Key: Int, Modifiers: Int): Boolean {
        if (!CustomChatModule.Enabled || Box == null) return false;
        if (Key == InputConstants.KEY_ESCAPE && ChatMenu.Close()) return true;
        if (Key == InputConstants.KEY_F && Modifiers and InputConstants.MOD_CONTROL != 0) {
            ToggleSearch();
            return true;
        }
        if (Key == InputConstants.KEY_TAB && ChatChannels.Available() && (Searching || !Text().startsWith(COMMAND))) {
            ChatChannels.Cycle(if (Modifiers and InputConstants.MOD_SHIFT != 0) -1 else 1);
            return true;
        }
        if (!Searching) return false;
        when (Key) {
            InputConstants.KEY_ESCAPE, InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER -> EndSearch();
            InputConstants.KEY_UP, InputConstants.KEY_DOWN -> return true;
            else -> return false;
        };
        return true;
    }

    fun Place(Left: Int, Top: Int, Right: Int, Unit: Float) {
        val Field: EditBox = Box ?: return;
        val Window: Int = Minecraft.getInstance().window.guiScale;
        Scale = Unit / Window;
        Field.x = (Left.toFloat() / Window).roundToInt();
        Field.y = (Top.toFloat() / Window).roundToInt();
        Field.width = maxOf(1, ((Right - Left) / Unit).toInt());
        val Longest: Int = if (Searching || Field.value.startsWith(COMMAND)) LONGEST else LONGEST - ChatChannels.Prefix().length;
        if (Field.value.length <= Longest) Field.setMaxLength(Longest);
        val Height: Int = Minecraft.getInstance().window.guiScaledHeight;
        Rise = maxOf(Field.y - 2, SUGGESTION_SPACE) - (Height - VANILLA_BOTTOM - 2);
    }

    @JvmStatic
    fun Offset(): Int {
        return if (CustomChatModule.Enabled) Rise else 0;
    }

    @JvmStatic
    fun Room(): Int {
        return Minecraft.getInstance().window.guiScaledWidth - (Box?.x ?: 0);
    }

    @JvmStatic
    fun Lifted(Event: MouseButtonEvent): MouseButtonEvent {
        return MouseButtonEvent(Event.x(), Event.y() - Offset(), Event.buttonInfo());
    }

    @JvmStatic
    fun Owns(Field: Any): Boolean {
        return CustomChatModule.Enabled && Field === Box && IsOpen();
    }

    @JvmStatic
    fun Begin(Graphics: GuiGraphicsExtractor, Field: EditBox) {
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Field.x.toFloat(), Field.y.toFloat());
        Graphics.pose().scale(Scale, Scale);
        Graphics.pose().translate(-Field.x.toFloat(), -Field.y.toFloat());
    }

    @JvmStatic
    fun Unscaled(Event: MouseButtonEvent, Field: EditBox): MouseButtonEvent {
        return MouseButtonEvent(Field.x + (Event.x() - Field.x) / Scale, Event.y(), Event.buttonInfo());
    }

    @JvmStatic
    fun Scaled(Position: Int, Field: EditBox): Int {
        return Field.x + ((Position - Field.x) * Scale).roundToInt();
    }
}