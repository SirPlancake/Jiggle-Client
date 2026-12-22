package dev.sirplancake.client.screen.widget;

import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class CheckboxWidget(private var Value: Boolean) : BaseWidget() {
    companion object {
        const val SIZE: Int = 20;
        private const val RADIUS: Int = 4;
        private const val ICON_SIZE: Int = 16;
    }

    private val Tick: Transition = Transition(Value);
    private val Hover: Transition = Transition();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Progress: Float = Tick.Toward(Value);
        val Outline: Int = ARGB.srgbLerp(Hover.Toward(IsOver(MouseX, MouseY)), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND);
        RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, RenderUtil.ScalePixels(RADIUS), Fade(ARGB.srgbLerp(Progress, Outline, ThemeUtil.ACCENT)), Fade(ARGB.srgbLerp(Progress, ThemeUtil.CARD, ThemeUtil.ACCENT)));
        if (Value) RenderUtil.Icon(Graphics, "check", X, Y, Width, Height, ICON_SIZE, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity * Progress));
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!IsOver(MouseX, MouseY)) return false;
        Value = !Value;
        return true;
    }
}
