package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import kotlin.math.roundToInt;

class RadioWidget(private val Options: List<String>, private var Value: String) : BaseWidget() {
    companion object {
        const val HEIGHT: Int = 20;
        private const val CIRCLE_SIZE: Int = 18;
        private const val DOT_SIZE: Int = 8;
        private const val LABEL_GAP: Int = 8;
        private const val OPTION_GAP: Int = 20;
    }

    private val Dots: List<Transition> = Options.map {
        Option: String -> Transition(Option == Value);
    };

    private val Hovers: List<Transition> = Options.map {
        _: String -> Transition();
    };

    fun FittingWidth(): Int {
        return OptionLeft(Options.size) - X - RenderUtil.ScalePixels(OPTION_GAP);
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Scale: Float = RenderUtil.TextScale();
        val Circle: Int = RenderUtil.ScalePixels(CIRCLE_SIZE);
        val Hovered: Int = OptionAt(MouseX, MouseY);
        Options.forEachIndexed {
            Index: Int, Option: String ->
            val Left: Int = OptionLeft(Index);
            val Top: Int = Y + (Height - Circle) / 2;
            val Progress: Float = Dots[Index].Toward(Option == Value);
            val Outline: Int = ARGB.srgbLerp(Hovers[Index].Toward(Hovered == Index), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND);
            val Dot: Int = (RenderUtil.ScalePixels(DOT_SIZE) * Progress).roundToInt();
            RenderUtil.RoundedBox(Graphics, Left, Top, Left + Circle, Top + Circle, Circle / 2, Fade(ARGB.srgbLerp(Progress, Outline, ThemeUtil.ACCENT)), Fade(ThemeUtil.CARD));
            if (Dot > 1) RenderUtil.RoundedFill(Graphics, Left + (Circle - Dot) / 2, Top + (Circle - Dot) / 2, Left + (Circle + Dot) / 2, Top + (Circle + Dot) / 2, Dot / 2, Fade(ThemeUtil.ACCENT));
            val Color: Int = if (Option == Value || Hovered == Index) ThemeUtil.FOREGROUND else ThemeUtil.MUTED_FOREGROUND;
            RenderUtil.Text(Graphics, Option, Left + Circle + RenderUtil.ScalePixels(LABEL_GAP), Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(Color), Scale);
        };
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        val Index: Int = OptionAt(MouseX, MouseY);
        if (Index < 0) return false;
        Value = Options[Index];
        return true;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return if (OptionAt(MouseX, MouseY) >= 0) CursorTypes.POINTING_HAND else null;
    }

    private fun OptionAt(MouseX: Int, MouseY: Int): Int {
        if (!IsOver(MouseX, MouseY)) return -1;
        return Options.indices.firstOrNull {
            Index: Int -> MouseX >= OptionLeft(Index) && MouseX < OptionLeft(Index) + OptionWidth(Index);
        } ?: -1;
    }

    private fun OptionLeft(Index: Int): Int {
        return X + (0 until Index).sumOf {
            Before: Int -> OptionWidth(Before) + RenderUtil.ScalePixels(OPTION_GAP);
        };
    }

    private fun OptionWidth(Index: Int): Int {
        return RenderUtil.ScalePixels(CIRCLE_SIZE) + RenderUtil.ScalePixels(LABEL_GAP) + RenderUtil.TextWidth(Options[Index], RenderUtil.TextScale());
    }
}
