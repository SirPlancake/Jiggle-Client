package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class SecretWidget(Value: String, MaxLength: Int, Placeholder: String, Allowed: (Char) -> Boolean, OnChange: (String) -> Unit) : BaseWidget() {
    companion object {
        const val HEIGHT: Int = 36;
        private const val GAP: Int = 8;
        private const val RADIUS: Int = 6;
        private const val ICON_SIZE: Int = 18;
    }

    private val Field: InputWidget = InputWidget(Value, MaxLength, Allowed, OnChange);
    private val Hover: Transition = Transition();

    init {
        Field.Placeholder = Placeholder;
        Field.Hidden = true;
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Field.SetBounds(X, Y, Width - Height - RenderUtil.ScalePixels(GAP), Height);
        Field.Opacity = Opacity;
        Field.Fill = Fill;
        Field.Render(Graphics, MouseX, MouseY);
        val Left: Int = EyeLeft();
        val Progress: Float = Hover.Toward(OverEye(MouseX, MouseY));
        RenderUtil.RoundedBox(Graphics, Left, Y, Left + Height, Y + Height, RenderUtil.ScalePixels(RADIUS), Fade(ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND)), Fade(ARGB.srgbLerp(Progress, Fill, ThemeUtil.BORDER)));
        RenderUtil.Icon(Graphics, if (Field.Hidden) "eye" else "eye-off", Left, Y, Height, Height, ICON_SIZE, Fade(ARGB.srgbLerp(Progress, ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND)));
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (OverEye(MouseX, MouseY)) {
            Field.Hidden = !Field.Hidden;
            return false;
        }
        Field.Focused = Field.IsOver(MouseX, MouseY);
        return Field.MouseClicked(MouseX, MouseY);
    }

    override fun MouseDragged(MouseX: Int, MouseY: Int) {
        Field.MouseDragged(MouseX, MouseY);
    }

    override fun CharTyped(Text: String) {
        Field.CharTyped(Text);
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        Field.KeyPressed(Key, Modifiers);
    }

    override fun IsTyping(): Boolean {
        return Field.IsTyping();
    }

    override fun Blur() {
        super.Blur();
        Field.Blur();
        Field.Hidden = true;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return if (OverEye(MouseX, MouseY)) CursorTypes.POINTING_HAND else Field.Cursor(MouseX, MouseY);
    }

    private fun EyeLeft(): Int {
        return X + Width - Height;
    }

    private fun OverEye(MouseX: Int, MouseY: Int): Boolean {
        return IsOver(MouseX, MouseY) && MouseX >= EyeLeft();
    }
}
