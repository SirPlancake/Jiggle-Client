package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class SelectWidget(private val Options: List<String>, Selected: Set<String>, private val Multiple: Boolean = false, private val Upward: Boolean = false, private val Colors: Map<String, Int> = mapOf(), private val OnChange: (Set<String>) -> Unit = {}) : BaseWidget() {
    companion object {
        const val WIDTH: Int = 180;
        const val HEIGHT: Int = 36;
        private const val RADIUS: Int = 6;
        private const val PADDING: Int = 12;
        private const val GAP: Int = 4;
        private const val OPTION_HEIGHT: Int = 32;
        private const val LIST_PADDING: Int = 4;
        private const val ICON_SIZE: Int = 18;
        private const val LISTED_LIMIT: Int = 2;
        private const val NONE_TEXT: String = "None";

        fun FitWidth(Options: List<String>): Int {
            val Scale: Float = RenderUtil.TextScale();
            val Longest: Int = Options.maxOfOrNull {
                Option: String -> RenderUtil.TextWidth(Option, Scale);
            } ?: 0;
            return RenderUtil.ScalePixels(WIDTH).coerceAtLeast(Longest + RenderUtil.ScalePixels(PADDING) + RenderUtil.ScalePixels(HEIGHT));
        }
    }

    private val Chosen: MutableSet<String> = Selected.toMutableSet();
    private var Open: Boolean = false;
    private val Highlight: Transition = Transition();
    private val Hover: Transition = Transition();
    private var Appear: Transition = Transition();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Scale: Float = RenderUtil.TextScale();
        val Fill: Int = ARGB.srgbLerp(Hover.Toward(IsOver(MouseX, MouseY) && !Open), ThemeUtil.CARD, ThemeUtil.BORDER);
        RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, RenderUtil.ScalePixels(RADIUS), Fade(ARGB.srgbLerp(Highlight.Toward(Open), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND)), Fade(Fill));
        RenderUtil.Text(Graphics, Summary(), X + RenderUtil.ScalePixels(PADDING), Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(ThemeUtil.FOREGROUND), Scale);
        RenderUtil.Icon(Graphics, "chevron-down", X + Width - Height, Y, Height, Height, ICON_SIZE, Fade(ThemeUtil.MUTED_FOREGROUND));
    }

    override fun RenderOverlay(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (!Open) return;
        val Progress: Float = Appear.Toward(true);
        val Scale: Float = RenderUtil.TextScale();
        val Padding: Int = RenderUtil.ScalePixels(LIST_PADDING);
        val Row: Int = RenderUtil.ScalePixels(OPTION_HEIGHT);
        val Radius: Int = RenderUtil.ScalePixels(RADIUS);
        RenderUtil.RoundedBox(Graphics, X, ListTop(), X + Width, ListTop() + ListHeight(), Radius, RenderUtil.WithAlpha(ThemeUtil.BORDER, Progress), RenderUtil.WithAlpha(ThemeUtil.CARD, Progress));
        Options.forEachIndexed {
            Index: Int, Option: String ->
            val Top: Int = ListTop() + Padding + Row * Index;
            val Hovered: Boolean = OptionAt(MouseX, MouseY) == Index;
            val Idle: Int = if (Hovered) ThemeUtil.BORDER else ThemeUtil.CARD;
            val Highlight: Int = if (!Multiple && Option in Chosen) ThemeUtil.ACCENT else Idle;
            RenderUtil.RoundedFill(Graphics, X + Padding, Top, X + Width - Padding, Top + Row, Radius - Padding / 2, RenderUtil.WithAlpha(Highlight, Progress));
            RenderUtil.Text(Graphics, Option, X + RenderUtil.ScalePixels(PADDING), Top + (Row - RenderUtil.TextHeight(Scale)) / 2, RenderUtil.WithAlpha(Colors[Option] ?: ThemeUtil.FOREGROUND, Progress), Scale);
            if (Multiple && Option in Chosen) RenderUtil.Icon(Graphics, "check", X + Width - Row - Padding, Top, Row, Row, ICON_SIZE, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Progress));
        };
    }

    override fun HasOverlay(): Boolean {
        return Open;
    }

    override fun Blur() {
        Open = false;
        Focused = false;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return if (IsOver(MouseX, MouseY) || Open && OptionAt(MouseX, MouseY) >= 0) CursorTypes.POINTING_HAND else null;
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        val Index: Int = if (Open) OptionAt(MouseX, MouseY) else -1;
        if (Index >= 0) {
            Choose(Options[Index]);
            return true;
        }
        if (IsOver(MouseX, MouseY)) {
            Open = !Open;
            Appear = Transition();
            return true;
        }
        Open = false;
        return false;
    }

    private fun Choose(Option: String) {
        if (Multiple) {
            if (!Chosen.remove(Option)) Chosen.add(Option);
            OnChange(Chosen.toSet());
            return;
        }
        Chosen.clear();
        Chosen.add(Option);
        Open = false;
        OnChange(Chosen.toSet());
    }

    private fun Summary(): String {
        if (Chosen.isEmpty()) return NONE_TEXT;
        if (Chosen.size > LISTED_LIMIT) return Chosen.size.toString() + " selected";
        return Options.filter {
            Option: String -> Option in Chosen;
        }.joinToString(", ");
    }

    private fun OptionAt(MouseX: Int, MouseY: Int): Int {
        val Top: Int = ListTop() + RenderUtil.ScalePixels(LIST_PADDING);
        if (MouseX < X || MouseX >= X + Width || MouseY < Top) return -1;
        val Index: Int = (MouseY - Top) / RenderUtil.ScalePixels(OPTION_HEIGHT);
        return if (Index < Options.size) Index else -1;
    }

    private fun ListTop(): Int {
        val Below: Int = Y + Height + RenderUtil.ScalePixels(GAP);
        if (!Upward && Below + ListHeight() <= Minecraft.getInstance().window.height) return Below;
        return Y - RenderUtil.ScalePixels(GAP) - ListHeight();
    }

    private fun ListHeight(): Int {
        return RenderUtil.ScalePixels(LIST_PADDING) * 2 + RenderUtil.ScalePixels(OPTION_HEIGHT) * Options.size;
    }
}
