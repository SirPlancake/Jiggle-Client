package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class StepperWidget(private val Minimum: Int, private val Maximum: Int, private var Value: Int, Label: (Int) -> String = Int::toString, private val OnChange: (Int) -> Unit) : BaseWidget() {
    companion object {
        const val WIDTH: Int = 140;
        const val HEIGHT: Int = 36;
        private const val BUTTON_WIDTH: Int = 36;
    }

    private val Minus: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.MINUS, true);
    private val Plus: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.PLUS, true);
    private val Number: NumberInputWidget = NumberInputWidget(Minimum, Maximum, Value, Label) {
        Typed: Int -> Set(Typed);
    };

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Button: Int = RenderUtil.ScalePixels(BUTTON_WIDTH);
        val Gap: Int = RenderUtil.ScalePixels(4);
        Minus.SetBounds(X, Y, Button, Height);
        Number.SetBounds(X + Button + Gap, Y, Width - (Button + Gap) * 2, Height);
        Plus.SetBounds(X + Width - Button, Y, Button, Height);
        listOf(Minus, Number, Plus).forEach {
            Part: BaseWidget ->
            Part.Opacity = Opacity;
            Part.Render(Graphics, MouseX, MouseY);
        };
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (Number.MouseClicked(MouseX, MouseY)) return true;
        Number.Finish(true);
        if (Minus.MouseClicked(MouseX, MouseY)) Set(Value - 1);
        if (Plus.MouseClicked(MouseX, MouseY)) Set(Value + 1);
        return Minus.IsOver(MouseX, MouseY) || Plus.IsOver(MouseX, MouseY);
    }

    override fun MouseDragged(MouseX: Int, MouseY: Int) {
        Number.MouseDragged(MouseX, MouseY);
    }

    override fun IsTyping(): Boolean {
        return Number.IsTyping();
    }

    override fun Refocus() {
        Number.Refocus();
    }

    override fun Blur() {
        Number.Finish(true);
        Focused = false;
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        Number.KeyPressed(Key, Modifiers);
    }

    override fun CharTyped(Text: String) {
        Number.CharTyped(Text);
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        if (Minus.IsOver(MouseX, MouseY) || Plus.IsOver(MouseX, MouseY)) return CursorTypes.POINTING_HAND;
        return Number.Cursor(MouseX, MouseY);
    }

    private fun Set(Next: Int) {
        Value = Next.coerceIn(Minimum, Maximum);
        Number.Show(Value);
        OnChange(Value);
    }
}
