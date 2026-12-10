package dev.sirplancake.client.screen.widget;

import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class IconButtonWidget(private val Symbol: Icon, private val Outlined: Boolean = false) : BaseWidget() {
    enum class Icon(val File: String) {
        GEAR("settings"), CLOSE("x"), PLUS("plus"), MINUS("minus")
    }

    companion object {
        const val SIZE: Int = 28;
        private const val ICON_SIZE: Int = 18;
        private const val RADIUS: Int = 6;
    }

    private val Hover: Transition = Transition();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Progress: Float = Hover.Toward(IsOver(MouseX, MouseY));
        val Radius: Int = RenderUtil.ScalePixels(RADIUS);
        if (Outlined) {
            RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, Radius, Fade(ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND)), Fade(ARGB.srgbLerp(Progress, ThemeUtil.CARD, ThemeUtil.BORDER)));
        } else {
            RenderUtil.RoundedFill(Graphics, X, Y, X + Width, Y + Height, Radius, RenderUtil.WithAlpha(ThemeUtil.BORDER, Opacity * Progress));
        }
        RenderUtil.Icon(Graphics, Symbol.File, X, Y, Width, Height, ICON_SIZE, Fade(ARGB.srgbLerp(Progress, ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND)));
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        return IsOver(MouseX, MouseY);
    }
}
