package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class ChipsWidget(private val Options: List<String>, Selected: Set<String>) : BaseWidget() {
    companion object {
        const val HEIGHT: Int = 28;
        private const val PADDING: Int = 12;
        private const val GAP: Int = 6;
    }

    private val Chosen: MutableSet<String> = Selected.toMutableSet();
    private val Fills: List<Transition> = Options.map {
        Option: String -> Transition(Option in Selected);
    };

    private val Hovers: List<Transition> = Options.map {
        _: String -> Transition();
    };

    fun FittingWidth(): Int {
        return ChipLeft(Options.size) - X - RenderUtil.ScalePixels(GAP);
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Scale: Float = RenderUtil.TextScale();
        val Hovered: Int = ChipAt(MouseX, MouseY);
        Options.forEachIndexed {
            Index: Int, Option: String ->
            val Left: Int = ChipLeft(Index);
            val Progress: Float = Fills[Index].Toward(Option in Chosen);
            val Idle: Int = ARGB.srgbLerp(Hovers[Index].Toward(Hovered == Index), ThemeUtil.CARD, ThemeUtil.BORDER);
            RenderUtil.RoundedBox(Graphics, Left, Y, Left + ChipWidth(Index), Y + Height, Height / 2, Fade(ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.ACCENT)), Fade(ARGB.srgbLerp(Progress, Idle, ThemeUtil.ACCENT)));
            RenderUtil.Text(Graphics, Option, Left + RenderUtil.ScalePixels(PADDING), Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(ThemeUtil.FOREGROUND), Scale);
        };
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        val Index: Int = ChipAt(MouseX, MouseY);
        if (Index < 0) return false;
        if (!Chosen.remove(Options[Index])) Chosen.add(Options[Index]);
        return true;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return if (ChipAt(MouseX, MouseY) >= 0) CursorTypes.POINTING_HAND else null;
    }

    private fun ChipAt(MouseX: Int, MouseY: Int): Int {
        if (!IsOver(MouseX, MouseY)) return -1;
        return Options.indices.firstOrNull {
            Index: Int -> MouseX >= ChipLeft(Index) && MouseX < ChipLeft(Index) + ChipWidth(Index);
        } ?: -1;
    }

    private fun ChipLeft(Index: Int): Int {
        return X + (0 until Index).sumOf {
            Before: Int -> ChipWidth(Before) + RenderUtil.ScalePixels(GAP);
        };
    }

    private fun ChipWidth(Index: Int): Int {
        return RenderUtil.TextWidth(Options[Index], RenderUtil.TextScale()) + RenderUtil.ScalePixels(PADDING) * 2;
    }
}
