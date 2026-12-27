package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorType;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class NumberInputWidget(private val Minimum: Int, private val Maximum: Int, private var Value: Int, private val Label: (Int) -> String = Int::toString, private val OnCommit: (Int) -> Unit) : BaseWidget() {
    companion object {
        private const val SHORTEST_LIMIT: Int = 4;
    }

    private val Field: InputWidget = InputWidget(Label(Value), maxOf(SHORTEST_LIMIT, Maximum.toString().length), {
        Character: Char -> Character.isDigit();
    }, {
        _: String ->
    });
    private var Editing: Boolean = false;

    init {
        Field.Centered = true;
    }

    fun Show(Next: Int) {
        Value = Next;
        if (!Editing) Field.SetText(Label(Next));
    }

    override fun IsTyping(): Boolean {
        return Editing;
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Field.SetBounds(X, Y, Width, Height);
        Field.Opacity = Opacity;
        Field.Fill = Fill;
        Field.Render(Graphics, MouseX, MouseY);
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!IsOver(MouseX, MouseY)) return false;
        Editing = true;
        Field.Focused = true;
        Field.MouseClicked(MouseX, MouseY);
        return true;
    }

    override fun MouseDragged(MouseX: Int, MouseY: Int) {
        if (Editing) Field.MouseDragged(MouseX, MouseY);
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        if (!Editing) return;
        if (Key == InputConstants.KEY_ESCAPE) {
            Finish(false);
            return;
        }
        if (Key == InputConstants.KEY_V && Modifiers and InputConstants.MOD_CONTROL != 0) SelectLabel();
        Field.KeyPressed(Key, Modifiers);
        if (!Field.Focused) Finish(true);
    }

    override fun CharTyped(Text: String) {
        if (!Editing) return;
        SelectLabel();
        Field.CharTyped(Text);
    }

    override fun Refocus() {
        Field.Refocus();
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return Field.Cursor(MouseX, MouseY);
    }

    fun Finish(Keep: Boolean) {
        if (!Editing) return;
        Editing = false;
        Field.Focused = false;
        val Typed: Int? = Field.Text().toIntOrNull()?.coerceIn(Minimum, Maximum);
        if (Keep && Typed != null && Typed != Value) {
            Value = Typed;
            OnCommit(Value);
        }
        Field.SetText(Label(Value));
    }

    private fun SelectLabel() {
        if (Field.Text().toIntOrNull() == null) Field.SelectAll();
    }
}
