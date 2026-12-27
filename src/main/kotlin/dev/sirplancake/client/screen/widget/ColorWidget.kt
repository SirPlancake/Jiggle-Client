package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import kotlin.math.roundToInt;

class ColorWidget(Value: Int, private val OnChange: (Int) -> Unit) : BaseWidget() {
    private enum class Part {
        NONE, SQUARE, HUE, ALPHA
    }

    companion object {
        const val WIDTH: Int = 156;
        const val HEIGHT: Int = 34;
        private const val RADIUS: Int = 6;
        private const val PADDING: Int = 8;
        private const val TEXT_SHRINK: Float = 0.8f;
        private const val SWATCH: Int = 20;
        private const val GAP: Int = 4;
        private const val POPOVER_PADDING: Int = 12;
        private const val SQUARE_SIZE: Int = 180;
        private const val HUE_HEIGHT: Int = 14;
        private const val SECTION_GAP: Int = 10;
        private const val PREVIEW_SIZE: Int = 32;
        private const val HEX_DIGITS: Int = 6;
        private const val HIGHEST_HUE: Float = 0.999f;
        private const val HANDLE_SIZE: Int = 12;
        private const val HUE_HANDLE_WIDTH: Int = 6;
        private const val CHECKER_SIZE: Int = 6;
        private const val CHECKER_DARK: Int = 0xFF3F3F46.toInt();
        private const val CHECKER_LIGHT: Int = 0xFFA1A1AA.toInt();
        private const val OPAQUE: Int = 0xFF000000.toInt();
        private const val WHITE: Int = 0xFFFFFFFF.toInt();
    }

    private var Open: Boolean = false;
    private val Highlight: Transition = Transition();
    private val Hover: Transition = Transition();
    private var Dragging: Part = Part.NONE;
    private var Hue: Float = 0.0f;
    private var Saturation: Float = 0.0f;
    private var Brightness: Float = 0.0f;
    private var RGB: Int = Value and 0xFFFFFF;
    private var Alpha: Int = Value ushr 24;
    private val HexField: InputWidget = InputWidget(Hex(), HEX_DIGITS + 1, {
        Character: Char -> Character == '#' || Character.isDigit() || Character.uppercaseChar() in 'A'..'F';
    }, {
        Text: String -> TypeHex(Text);
    });

    init {
        ReadHSV(RGB);
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Scale: Float = RenderUtil.TextScale() * TEXT_SHRINK;
        val Padding: Int = RenderUtil.ScalePixels(PADDING);
        val Swatch: Int = RenderUtil.ScalePixels(SWATCH);
        val Shade: Int = ARGB.srgbLerp(Hover.Toward(IsOver(MouseX, MouseY) && !Open), Fill, ThemeUtil.BORDER);
        RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, RenderUtil.ScalePixels(RADIUS), Fade(ARGB.srgbLerp(Highlight.Toward(Open), ThemeUtil.BORDER, ThemeUtil.MUTED_FOREGROUND)), Fade(Shade));
        DrawCheckers(Graphics, X + Padding, Y + (Height - Swatch) / 2, Swatch, Swatch);
        Graphics.fill(X + Padding, Y + (Height - Swatch) / 2, X + Padding + Swatch, Y + (Height + Swatch) / 2, Fade(Combined()));
        RenderUtil.Text(Graphics, Hex(), X + Padding * 2 + Swatch, Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(ThemeUtil.FOREGROUND), Scale);
        val Percent: String = ((Alpha * 100 + 127) / 255).toString() + "%";
        RenderUtil.Text(Graphics, Percent, X + Width - Padding - RenderUtil.TextWidth(Percent, Scale), Y + (Height - RenderUtil.TextHeight(Scale)) / 2, Fade(ThemeUtil.MUTED_FOREGROUND), Scale);
    }

    override fun RenderOverlay(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (!Open) return;
        val Size: Int = RenderUtil.ScalePixels(SQUARE_SIZE);
        val Left: Int = ContentLeft();
        val SquareTop: Int = SquareTop();
        val HueTop: Int = HueTop();
        val HueHeight: Int = RenderUtil.ScalePixels(HUE_HEIGHT);
        val AlphaTop: Int = AlphaTop();
        val PreviewTop: Int = PreviewTop();
        val Preview: Int = RenderUtil.ScalePixels(PREVIEW_SIZE);
        val Radius: Int = RenderUtil.ScalePixels(RADIUS);
        RenderUtil.RoundedBox(Graphics, PopoverLeft(), PopoverTop(), X + Width, PopoverTop() + PopoverHeight(), Radius, ThemeUtil.BORDER, ThemeUtil.CARD);
        for (Column: Int in 0 until Size) Graphics.fillGradient(Left + Column, SquareTop, Left + Column + 1, SquareTop + Size, Mth.hsvToArgb(Hue, Column / (Size - 1).toFloat(), 1.0f, 255), OPAQUE);
        for (Column: Int in 0 until Size) Graphics.fill(Left + Column, HueTop, Left + Column + 1, HueTop + HueHeight, Mth.hsvToArgb(Column / Size.toFloat(), 1.0f, 1.0f, 255));
        DrawSquareHandle(Graphics, Left + (Saturation * (Size - 1)).toInt(), SquareTop + ((1.0f - Brightness) * (Size - 1)).toInt());
        DrawHueHandle(Graphics, Left + (Hue * (Size - 1)).toInt(), HueTop, HueHeight);
        DrawCheckers(Graphics, Left, AlphaTop, Size, HueHeight);
        for (Column: Int in 0 until Size) Graphics.fill(Left + Column, AlphaTop, Left + Column + 1, AlphaTop + HueHeight, (Column * 255 / (Size - 1) shl 24) or RGB);
        DrawHueHandle(Graphics, Left + Alpha * (Size - 1) / 255, AlphaTop, HueHeight);
        DrawCheckers(Graphics, Left, PreviewTop, Preview, Preview);
        Graphics.fill(Left, PreviewTop, Left + Preview, PreviewTop + Preview, Combined());
        if (!HexField.Focused) HexField.SetText(Hex());
        HexField.SetBounds(Left + Preview + RenderUtil.ScalePixels(PADDING), PreviewTop, Size - Preview - RenderUtil.ScalePixels(PADDING), Preview);
        HexField.Render(Graphics, MouseX, MouseY);
    }

    override fun IsTyping(): Boolean {
        return HexField.Focused;
    }

    override fun Blur() {
        Open = false;
        Dragging = Part.NONE;
        HexField.Focused = false;
        Focused = false;
    }

    override fun KeyPressed(Key: Int, Modifiers: Int) {
        HexField.KeyPressed(Key, Modifiers);
    }

    override fun CharTyped(Text: String) {
        HexField.CharTyped(Text);
    }

    override fun HasOverlay(): Boolean {
        return Open;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        if (Open && HexField.IsOver(MouseX, MouseY)) return CursorTypes.IBEAM;
        return if (Dragging != Part.NONE || PartAt(MouseX, MouseY) != Part.NONE || IsOver(MouseX, MouseY)) CursorTypes.POINTING_HAND else null;
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        HexField.Focused = Open && HexField.IsOver(MouseX, MouseY);
        if (HexField.Focused) return HexField.MouseClicked(MouseX, MouseY);
        val Clicked: Part = PartAt(MouseX, MouseY);
        if (Clicked != Part.NONE) {
            Dragging = Clicked;
            MouseDragged(MouseX, MouseY);
            return true;
        }
        if (IsOver(MouseX, MouseY)) {
            Open = !Open;
            return true;
        }
        val Inside: Boolean = Open && MouseX >= PopoverLeft() && MouseX < X + Width && MouseY >= PopoverTop() && MouseY < PopoverTop() + PopoverHeight();
        if (!Inside) Open = false;
        return Inside;
    }

    override fun MouseDragged(MouseX: Int, MouseY: Int) {
        if (Dragging == Part.NONE) {
            HexField.MouseDragged(MouseX, MouseY);
            return;
        }
        val Size: Int = RenderUtil.ScalePixels(SQUARE_SIZE);
        val Across: Float = ((MouseX - ContentLeft()) / (Size - 1).toFloat()).coerceIn(0.0f, 1.0f);
        if (Dragging == Part.ALPHA) {
            Set(RGB, (Across * 255).roundToInt());
            return;
        }
        if (Dragging == Part.HUE) {
            Hue = minOf(Across, HIGHEST_HUE);
        } else {
            Saturation = Across;
            Brightness = 1.0f - ((MouseY - SquareTop()) / (Size - 1).toFloat()).coerceIn(0.0f, 1.0f);
        }
        Set(Mth.hsvToRgb(Hue, Saturation, Brightness) and 0xFFFFFF, Alpha);
    }

    override fun MouseReleased() {
        Dragging = Part.NONE;
    }

    private fun TypeHex(Text: String) {
        val Digits: String = Text.removePrefix("#");
        if (Digits.length != HEX_DIGITS) return;
        val Next: Int = Digits.toIntOrNull(16) ?: return;
        ReadHSV(Next);
        Set(Next, Alpha);
    }

    private fun Set(NextRGB: Int, NextAlpha: Int) {
        if (NextRGB == RGB && NextAlpha == Alpha) return;
        RGB = NextRGB;
        Alpha = NextAlpha;
        OnChange(Combined());
    }

    private fun Combined(): Int {
        return (Alpha shl 24) or RGB;
    }

    private fun DrawCheckers(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, AreaWidth: Int, AreaHeight: Int) {
        val Cell: Int = RenderUtil.ScalePixels(CHECKER_SIZE);
        Graphics.fill(Left, Top, Left + AreaWidth, Top + AreaHeight, Fade(CHECKER_DARK));
        for (Row: Int in 0 until AreaHeight step Cell) {
            for (Column: Int in (Row / Cell % 2) * Cell until AreaWidth step Cell * 2) {
                Graphics.fill(Left + Column, Top + Row, Left + minOf(Column + Cell, AreaWidth), Top + minOf(Row + Cell, AreaHeight), Fade(CHECKER_LIGHT));
            }
        }
    }

    private fun PartAt(MouseX: Int, MouseY: Int): Part {
        if (!Open) return Part.NONE;
        val Size: Int = RenderUtil.ScalePixels(SQUARE_SIZE);
        if (MouseX < ContentLeft() || MouseX >= ContentLeft() + Size) return Part.NONE;
        if (MouseY >= SquareTop() && MouseY < SquareTop() + Size) return Part.SQUARE;
        if (MouseY >= HueTop() && MouseY < HueTop() + RenderUtil.ScalePixels(HUE_HEIGHT)) return Part.HUE;
        if (MouseY >= AlphaTop() && MouseY < AlphaTop() + RenderUtil.ScalePixels(HUE_HEIGHT)) return Part.ALPHA;
        return Part.NONE;
    }

    private fun DrawSquareHandle(Graphics: GuiGraphicsExtractor, CenterX: Int, CenterY: Int) {
        val Half: Int = RenderUtil.ScalePixels(HANDLE_SIZE) / 2;
        val Ring: Int = RenderUtil.ScalePixels(2);
        RenderUtil.RoundedFill(Graphics, CenterX - Half - 1, CenterY - Half - 1, CenterX + Half + 1, CenterY + Half + 1, Half + 1, ThemeUtil.PRIMARY_FOREGROUND);
        RenderUtil.RoundedFill(Graphics, CenterX - Half, CenterY - Half, CenterX + Half, CenterY + Half, Half, WHITE);
        RenderUtil.RoundedFill(Graphics, CenterX - Half + Ring, CenterY - Half + Ring, CenterX + Half - Ring, CenterY + Half - Ring, Half - Ring, RGB or OPAQUE);
    }

    private fun DrawHueHandle(Graphics: GuiGraphicsExtractor, CenterX: Int, Top: Int, BarHeight: Int) {
        val Half: Int = RenderUtil.ScalePixels(HUE_HANDLE_WIDTH) / 2;
        val Overhang: Int = RenderUtil.ScalePixels(2);
        RenderUtil.RoundedFill(Graphics, CenterX - Half - 1, Top - Overhang - 1, CenterX + Half + 1, Top + BarHeight + Overhang + 1, Half + 1, ThemeUtil.PRIMARY_FOREGROUND);
        RenderUtil.RoundedFill(Graphics, CenterX - Half, Top - Overhang, CenterX + Half, Top + BarHeight + Overhang, Half, WHITE);
    }

    private fun ReadHSV(Color: Int) {
        val Red: Float = (Color shr 16 and 0xFF) / 255.0f;
        val Green: Float = (Color shr 8 and 0xFF) / 255.0f;
        val Blue: Float = (Color and 0xFF) / 255.0f;
        val Highest: Float = maxOf(Red, Green, Blue);
        val Range: Float = Highest - minOf(Red, Green, Blue);
        val Sector: Float = when {
            Range == 0.0f -> 0.0f;
            Highest == Red -> (Green - Blue) / Range;
            Highest == Green -> (Blue - Red) / Range + 2.0f;
            else -> (Red - Green) / Range + 4.0f;
        };
        Hue = (Sector / 6.0f + 1.0f) % 1.0f;
        Saturation = if (Highest == 0.0f) 0.0f else Range / Highest;
        Brightness = Highest;
    }

    private fun PopoverLeft(): Int {
        return X + Width - PopoverWidth();
    }

    private fun PopoverTop(): Int {
        val Below: Int = Y + Height + RenderUtil.ScalePixels(GAP);
        if (Below + PopoverHeight() <= Minecraft.getInstance().window.height) return Below;
        return maxOf(0, Y - RenderUtil.ScalePixels(GAP) - PopoverHeight());
    }

    private fun PopoverWidth(): Int {
        return RenderUtil.ScalePixels(POPOVER_PADDING) * 2 + RenderUtil.ScalePixels(SQUARE_SIZE);
    }

    private fun PopoverHeight(): Int {
        return RenderUtil.ScalePixels(POPOVER_PADDING) * 2 + RenderUtil.ScalePixels(SQUARE_SIZE) + RenderUtil.ScalePixels(SECTION_GAP) * 3 + RenderUtil.ScalePixels(HUE_HEIGHT) * 2 + RenderUtil.ScalePixels(PREVIEW_SIZE);
    }

    private fun ContentLeft(): Int {
        return PopoverLeft() + RenderUtil.ScalePixels(POPOVER_PADDING);
    }

    private fun SquareTop(): Int {
        return PopoverTop() + RenderUtil.ScalePixels(POPOVER_PADDING);
    }

    private fun HueTop(): Int {
        return SquareTop() + RenderUtil.ScalePixels(SQUARE_SIZE) + RenderUtil.ScalePixels(SECTION_GAP);
    }

    private fun AlphaTop(): Int {
        return HueTop() + RenderUtil.ScalePixels(HUE_HEIGHT) + RenderUtil.ScalePixels(SECTION_GAP);
    }

    private fun PreviewTop(): Int {
        return AlphaTop() + RenderUtil.ScalePixels(HUE_HEIGHT) + RenderUtil.ScalePixels(SECTION_GAP);
    }

    private fun Hex(): String {
        return "#" + String.format("%06X", RGB);
    }
}
