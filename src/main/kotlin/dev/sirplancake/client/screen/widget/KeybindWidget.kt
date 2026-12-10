package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import org.lwjgl.glfw.GLFW;

class KeybindWidget(private var Value: InputConstants.Key) : BaseWidget() {
    companion object {
        const val WIDTH: Int = 180;
        const val HEIGHT: Int = 36;
        private const val RADIUS: Int = 6;
        private const val WAITING_TEXT: String = "Press a key...";
        private const val NONE_TEXT: String = "None";
    }

    private var Waiting: Boolean = false;
    private val Highlight: Transition = Transition();
    private val Hover: Transition = Transition();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Scale: Float = RenderUtil.TextScale();
        val Shown: String = if (Waiting) WAITING_TEXT else if (Value == InputConstants.UNKNOWN) NONE_TEXT else Value.displayName.string;
        val Fill: Int = ARGB.srgbLerp(Hover.Toward(IsOver(MouseX, MouseY) && !Waiting), ThemeUtil.CARD, ThemeUtil.BORDER);
        RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, RenderUtil.ScalePixels(RADIUS), Fade(ARGB.srgbLerp(Highlight.Toward(Waiting), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND)), Fade(Fill));
        RenderUtil.Text(Graphics, Shown, X + (Width - RenderUtil.TextWidth(Shown, Scale)) / 2, Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(if (Waiting) ThemeUtil.MUTED_FOREGROUND else ThemeUtil.FOREGROUND), Scale);
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!IsOver(MouseX, MouseY)) return false;
        Waiting = !Waiting;
        return true;
    }

    override fun IsTyping(): Boolean {
        return Waiting;
    }

    override fun Blur() {
        Waiting = false;
        Focused = false;
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        if (!Waiting) return;
        Waiting = false;
        if (Key == GLFW.GLFW_KEY_ESCAPE) return;
        Value = if (Key == GLFW.GLFW_KEY_BACKSPACE) InputConstants.UNKNOWN else InputConstants.Type.KEYSYM.getOrCreate(Key);
    }
}
