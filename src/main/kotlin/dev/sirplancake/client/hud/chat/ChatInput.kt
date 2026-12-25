package dev.sirplancake.client.hud.chat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.MouseButtonEvent;
import kotlin.math.ceil;
import kotlin.math.roundToInt;

object ChatInput {
    private const val LONGEST: Int = 256;
    private const val VANILLA_FLOOR: Int = 14;
    private const val LIST_HEIGHT: Int = 126;
    private const val COMMAND: String = "/";

    private var Box: EditBox? = null;
    private var Draft: String = "";
    private var Scale: Float = 1.0f;
    private var ListFloor: Int = 0;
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
        ListFloor = maxOf(Field.y - 2, ceil(LIST_HEIGHT * Scale).toInt());
    }

    @JvmStatic
    fun Room(): Int {
        return ((Minecraft.getInstance().window.guiScaledWidth - (Box?.x ?: 0)) / Scale).toInt();
    }

    @JvmStatic
    fun Lifted(Event: MouseButtonEvent): MouseButtonEvent {
        return MouseButtonEvent(ListX(Event.x()), ListY(Event.y()), Event.buttonInfo());
    }

    @JvmStatic
    fun ListX(X: Double): Double {
        val Field: EditBox = Box ?: return X;
        return if (Owns(Field)) Field.x + (X - Field.x) / Scale else X;
    }

    @JvmStatic
    fun ListY(Y: Double): Double {
        val Field: EditBox = Box ?: return Y;
        return if (Owns(Field)) VanillaFloor() + (Y - ListFloor) / Scale else Y;
    }

    @JvmStatic
    fun Owns(Field: Any): Boolean {
        return CustomChatModule.Enabled && Field === Box && IsOpen();
    }

    @JvmStatic
    fun Begin(Graphics: GuiGraphicsExtractor, Field: EditBox) {
        Resize(Graphics, Field.x, Field.y, Field.y);
    }

    @JvmStatic
    fun BeginList(Graphics: GuiGraphicsExtractor, Field: EditBox) {
        Resize(Graphics, Field.x, VanillaFloor(), ListFloor);
    }

    @JvmStatic
    fun Unscaled(Event: MouseButtonEvent, Field: EditBox): MouseButtonEvent {
        return MouseButtonEvent(Field.x + (Event.x() - Field.x) / Scale, Event.y(), Event.buttonInfo());
    }

    private fun Resize(Graphics: GuiGraphicsExtractor, Left: Int, OldY: Int, NewY: Int) {
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Left.toFloat(), NewY.toFloat());
        Graphics.pose().scale(Scale, Scale);
        Graphics.pose().translate(-Left.toFloat(), -OldY.toFloat());
    }

    private fun VanillaFloor(): Int {
        return Minecraft.getInstance().window.guiScaledHeight - VANILLA_FLOOR;
    }
}