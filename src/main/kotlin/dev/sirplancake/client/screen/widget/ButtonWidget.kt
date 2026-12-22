package dev.sirplancake.client.screen.widget;

import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class ButtonWidget(private val Label: String, private val Filled: Boolean, private val Symbol: String? = null, private val OnPress: () -> Unit) : BaseWidget() {
    companion object {
        const val HEIGHT: Int = 36;
        private const val RADIUS: Int = 6;
        private const val PADDING: Int = 16;
        private const val ICON_SIZE: Int = 16;
        private const val ICON_GAP: Int = 8;
    }

    private val Hover: Transition = Transition();

    fun FittingWidth(): Int {
        return ContentWidth() + RenderUtil.ScalePixels(PADDING) * 2;
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Progress: Float = Hover.Toward(IsOver(MouseX, MouseY));
        val Scale: Float = RenderUtil.TextScale();
        val Radius: Int = RenderUtil.ScalePixels(RADIUS);
        if (Filled) {
            RenderUtil.RoundedFill(Graphics, X, Y, X + Width, Y + Height, Radius, Fade(ARGB.srgbLerp(Progress, ThemeUtil.ACCENT, ThemeUtil.ACCENT_HOVER)));
        } else {
            RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, Radius, Fade(ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.ACCENT)), Fade(ARGB.srgbLerp(Progress, ThemeUtil.CARD, ThemeUtil.BORDER)));
        }
        val Left: Int = X + (Width - ContentWidth()) / 2;
        if (Symbol != null) RenderUtil.Icon(Graphics, Symbol, Left, Y, RenderUtil.ScalePixels(ICON_SIZE), Height, ICON_SIZE, Fade(ThemeUtil.FOREGROUND));
        RenderUtil.Text(Graphics, Label, Left + IconSpace(), Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(ThemeUtil.FOREGROUND), Scale);
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!IsOver(MouseX, MouseY)) return false;
        OnPress();
        return true;
    }

    private fun ContentWidth(): Int {
        return IconSpace() + RenderUtil.TextWidth(Label, RenderUtil.TextScale());
    }

    private fun IconSpace(): Int {
        return if (Symbol == null) 0 else RenderUtil.ScalePixels(ICON_SIZE) + RenderUtil.ScalePixels(ICON_GAP);
    }
}
