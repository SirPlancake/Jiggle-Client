package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

abstract class BaseWidget {
    var X: Int = 0;
    var Y: Int = 0;
    var Width: Int = 0;
    var Height: Int = 0;
    open var Focused: Boolean = false;
    var Opacity: Float = 1.0f;
    var Fill: Int = ThemeUtil.CARD;

    fun SetBounds(NewX: Int, NewY: Int, NewWidth: Int, NewHeight: Int) {
        X = NewX;
        Y = NewY;
        Width = NewWidth;
        Height = NewHeight;
    }

    fun IsOver(MouseX: Int, MouseY: Int): Boolean {
        return MouseX >= X && MouseX < X + Width && MouseY >= Y && MouseY < Y + Height;
    }

    protected fun Fade(Color: Int): Int {
        return RenderUtil.WithAlpha(Color, Opacity);
    }

    abstract fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int);

    open fun RenderOverlay(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
    }

    open fun HasOverlay(): Boolean {
        return false;
    }

    open fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        return false;
    }

    open fun MouseDragged(MouseX: Int, MouseY: Int) {
    }

    open fun MouseReleased() {
    }

    open fun CharTyped(Text: String) {
    }

    open fun KeyPressed(Key: Int, Modifiers: Int) {
    }

    open fun IsTyping(): Boolean {
        return false;
    }

    open fun Refocus() {
    }

    open fun Blur() {
        Focused = false;
    }

    open fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return if (IsOver(MouseX, MouseY)) CursorTypes.POINTING_HAND else null;
    }
}
