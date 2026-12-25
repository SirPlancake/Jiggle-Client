package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.TextInput;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import kotlin.math.abs;
import kotlin.math.roundToInt;

class InputWidget(private var Value: String, private val MaxLength: Int, private val Allowed: (Char) -> Boolean, private val OnChange: (String) -> Unit) : BaseWidget() {
    companion object {
        private const val RADIUS: Int = 6;
        private const val PADDING: Int = 10;
        private const val BLINK_MILLISECONDS: Long = 500;
        private const val DOT: String = "•";
    }

    override var Focused: Boolean = false
        set(Next) {
            field = Next;
            if (Next) TextInput.Start(this) else TextInput.Stop(this);
        }
    var Centered: Boolean = false;
    var Framed: Boolean = true;
    var Hidden: Boolean = false;
    var Placeholder: String = "";
    private val Highlight: Transition = Transition();
    private var Caret: Int = Value.length;
    private var Anchor: Int = Value.length;
    private var Offset: Int = 0;

    fun Text(): String {
        return Value;
    }

    fun SetText(Next: String) {
        Value = Next.take(MaxLength);
        MoveTo(Value.length);
    }

    fun SelectAll() {
        Anchor = 0;
        Caret = Value.length;
    }

    override fun IsTyping(): Boolean {
        return Focused;
    }

    override fun Refocus() {
        if (Focused) Focused = true;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return if (IsOver(MouseX, MouseY)) CursorTypes.IBEAM else null;
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Scale: Float = RenderUtil.TextScale();
        FollowCaret();
        val TextX: Int = TextLeft();
        val TextY: Int = Y + (Height - RenderUtil.TextHeight(Scale)) / 2;
        if (Framed) RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, RenderUtil.ScalePixels(RADIUS), Fade(ARGB.srgbLerp(Highlight.Toward(Focused), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND)), Fade(ThemeUtil.CARD));
        if (!Focused) Anchor = Caret;
        val Inset: Int = RenderUtil.ScalePixels(PADDING) / 2;
        Graphics.enableScissor(X + Inset, Y, X + Width - Inset, Y + Height);
        if (HasSelection()) Graphics.fill(PositionOf(SelectionStart()), TextY - Scale.roundToInt() * 2, PositionOf(SelectionEnd()), TextY + RenderUtil.TextHeight(Scale) + Scale.roundToInt() * 2, Fade(ThemeUtil.ACCENT));
        if (Value.isEmpty()) RenderUtil.Text(Graphics, Placeholder, TextX, TextY, Fade(ThemeUtil.MUTED_FOREGROUND), Scale);
        RenderUtil.Text(Graphics, Shown(), TextX, TextY, Fade(ThemeUtil.FOREGROUND), Scale);
        if (Focused) TextInput.Place(PositionOf(Caret), Y, PositionOf(Caret), Y + Height);
        if (Focused && !HasSelection() && System.currentTimeMillis() / BLINK_MILLISECONDS % 2 == 0L) {
            val CaretX: Int = PositionOf(Caret);
            Graphics.fill(CaretX, TextY - Scale.roundToInt(), CaretX + maxOf(1, (Scale / 2).roundToInt()), TextY + RenderUtil.TextHeight(Scale) + Scale.roundToInt(), Fade(ThemeUtil.FOREGROUND));
        }
        Graphics.disableScissor();
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!IsOver(MouseX, MouseY)) return false;
        MoveTo(IndexAt(MouseX));
        return true;
    }

    override fun MouseDragged(MouseX: Int, MouseY: Int) {
        if (Focused) Caret = IndexAt(MouseX);
    }

    override fun CharTyped(Text: String) {
        if (Focused) Insert(Text);
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        if (!Focused) return;
        if (Modifiers and InputConstants.MOD_CONTROL != 0) {
            PressShortcut(Key);
            return;
        }
        val Extend: Boolean = Modifiers and InputConstants.MOD_SHIFT != 0;
        when (Key) {
            InputConstants.KEY_BACKSPACE -> if (HasSelection()) Replace("") else if (Caret > 0) Change(Value.removeRange(Caret - 1, Caret), Caret - 1);
            InputConstants.KEY_DELETE -> if (HasSelection()) Replace("") else if (Caret < Value.length) Change(Value.removeRange(Caret, Caret + 1), Caret);
            InputConstants.KEY_LEFT -> MoveTo(if (HasSelection() && !Extend) SelectionStart() else Caret - 1, Extend);
            InputConstants.KEY_RIGHT -> MoveTo(if (HasSelection() && !Extend) SelectionEnd() else Caret + 1, Extend);
            InputConstants.KEY_HOME -> MoveTo(0, Extend);
            InputConstants.KEY_END -> MoveTo(Value.length, Extend);
            InputConstants.KEY_RETURN, InputConstants.KEY_NUMPADENTER, InputConstants.KEY_ESCAPE -> Focused = false;
        }
    }

    private fun Shown(): String {
        return if (Hidden) DOT.repeat(Value.length) else Value;
    }

    private fun PressShortcut(Key: Int) {
        val Clipboard: KeyboardHandler = Minecraft.getInstance().keyboardHandler;
        val Chosen: String = Value.substring(SelectionStart(), SelectionEnd());
        when (Key) {
            InputConstants.KEY_A -> SelectAll();
            InputConstants.KEY_C -> if (HasSelection() && !Hidden) Clipboard.clipboard = Chosen;
            InputConstants.KEY_X -> if (HasSelection() && !Hidden) {
                Clipboard.clipboard = Chosen;
                Replace("");
            }
            InputConstants.KEY_V -> Insert(Clipboard.clipboard);
        }
    }

    private fun MoveTo(Position: Int, Extend: Boolean = false) {
        Caret = Position.coerceIn(0, Value.length);
        if (!Extend) Anchor = Caret;
    }

    private fun HasSelection(): Boolean {
        return Anchor != Caret;
    }

    private fun SelectionStart(): Int {
        return minOf(Anchor, Caret);
    }

    private fun SelectionEnd(): Int {
        return maxOf(Anchor, Caret);
    }

    private fun Insert(Text: String) {
        val Kept: String = Text.filter {
            Character: Char -> Allowed(Character);
        }.take(MaxLength - Value.length + SelectionEnd() - SelectionStart());
        if (Kept.isNotEmpty()) Replace(Kept);
    }

    private fun Replace(Text: String) {
        Change(Value.replaceRange(SelectionStart(), SelectionEnd(), Text), SelectionStart() + Text.length);
    }

    private fun Change(Next: String, NextCaret: Int) {
        Value = Next;
        MoveTo(NextCaret);
        OnChange(Value);
    }

    private fun IndexAt(MouseX: Int): Int {
        return (0..Value.length).minBy {
            Index: Int -> abs(PositionOf(Index) - MouseX);
        };
    }

    private fun PositionOf(Index: Int): Int {
        return TextLeft() + RenderUtil.TextWidth(Shown().substring(0, Index), RenderUtil.TextScale());
    }

    private fun TextLeft(): Int {
        return if (Centered) X + (Width - RenderUtil.TextWidth(Shown(), RenderUtil.TextScale())) / 2 else X + RenderUtil.ScalePixels(PADDING) - Offset;
    }

    private fun FollowCaret() {
        val Scale: Float = RenderUtil.TextScale();
        val View: Int = Width - RenderUtil.ScalePixels(PADDING) * 2;
        val CaretX: Int = RenderUtil.TextWidth(Shown().substring(0, Caret), Scale);
        if (CaretX - Offset > View) Offset = CaretX - View;
        if (CaretX < Offset) Offset = CaretX;
        Offset = Offset.coerceIn(0, maxOf(0, RenderUtil.TextWidth(Shown(), Scale) - View));
    }
}
