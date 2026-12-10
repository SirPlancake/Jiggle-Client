package dev.sirplancake.client.screen.widget;

import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class SwitchWidget(private var Value: Boolean, private val OnChange: (Boolean) -> Unit) : BaseWidget() {
    companion object {
        const val WIDTH: Int = 44;
        const val HEIGHT: Int = 24;
        private const val KNOB_INSET: Int = 2;
        private const val SLIDE_RATE: Float = 20.0f;
    }

    private var Progress: Float = if (Value) 1.0f else 0.0f;
    private var LastFrame: Long = System.nanoTime();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Progress = AnimationUtil.Approach(Progress, if (Value) 1.0f else 0.0f, SLIDE_RATE, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
        val Inset: Int = RenderUtil.ScalePixels(KNOB_INSET);
        val Knob: Int = Height - Inset * 2;
        val KnobX: Int = X + Inset + ((Width - Inset * 2 - Knob) * Progress).toInt();
        RenderUtil.RoundedFill(Graphics, X, Y, X + Width, Y + Height, Height / 2, Fade(ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.ACCENT)));
        RenderUtil.RoundedFill(Graphics, KnobX, Y + Inset, KnobX + Knob, Y + Inset + Knob, Knob / 2, Fade(ThemeUtil.FOREGROUND));
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!IsOver(MouseX, MouseY)) return false;
        Value = !Value;
        OnChange(Value);
        return true;
    }
}
