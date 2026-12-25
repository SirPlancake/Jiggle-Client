package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.LevelProgress;
import dev.sirplancake.client.profile.NameStyle;
import dev.sirplancake.client.profile.WorthItem;
import dev.sirplancake.client.screen.Box;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.RainbowUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import kotlin.math.roundToInt;

class ProfilePainter(private val Graphics: GuiGraphicsExtractor, private val Left: Int, private val Top: Int, val Width: Int, val Height: Int, private val Opacity: Float, val Player: PlayerFigure, private val MouseX: Int, private val MouseY: Int) {
    companion object {
        const val GAP: Int = 10;
        const val PADDING: Int = 14;
        const val SMALL: Float = 0.8f;
        const val GOLD: Int = 0xFFEAB308.toInt();
        const val HIDDEN: String = "Hidden";
        private const val HIDDEN_ICON: Int = 26;
        private const val HIDDEN_SIZE: Float = 1.3f;
        private const val HEADING_HEIGHT: Int = 36;
        private const val RADIUS: Int = 6;
        private const val BAR_HEIGHT: Int = 8;
        private const val MARKER_WIDTH: Int = 4;
        private const val MARKER_HEIGHT: Int = 16;
        private const val ICON_SIZE: Int = 28;
        private const val COMPACT_ICON: Int = 28;
        private const val COMPACT_SPACE: Int = 38;
        private const val COMPACT_NAME: Int = 7;
        private const val COMPACT_BAR: Int = 9;
        private const val SLOT_ICON: Int = 34;
        private const val SLOT_EDGE: Int = 5;
        private const val SLOT_TINT: Float = 0.55f;
        private const val FIGURE_OPACITY: Float = 0.5f;
        private const val ELLIPSIS: String = "...";
        private const val ICON_NANOS: Long = 4_000_000L;
    }

    private val Unit: Float = RenderUtil.TextScale() / 2.0f;
    private var IconNanos: Long = 0L;
    var Hint: List<String>? = null
        private set;
    var Picked: (() -> WorthModal?)? = null
        private set;

    fun Text(Shown: String, X: Int, CenterY: Int, Color: Int = ThemeUtil.FOREGROUND, Size: Float = 1.0f) {
        val Scale: Float = RenderUtil.TextScale() * Size;
        RenderUtil.Text(Graphics, Shown, RealX(X), RealY(CenterY) - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(Color, Opacity), Scale);
    }

    fun TextRight(Shown: String, Right: Int, CenterY: Int, Color: Int = ThemeUtil.FOREGROUND, Size: Float = 1.0f) {
        Text(Shown, Right - TextWidth(Shown, Size), CenterY, Color, Size);
    }

    fun TextMiddle(Shown: String, Middle: Int, CenterY: Int, Color: Int = ThemeUtil.FOREGROUND, Size: Float = 1.0f) {
        Text(Shown, Middle - TextWidth(Shown, Size) / 2, CenterY, Color, Size);
    }

    fun Rainbow(Shown: String, X: Int, CenterY: Int, Size: Float = 1.0f) {
        val Scale: Float = RenderUtil.TextScale() * Size;
        RainbowUtil.Text(Graphics, Shown, RealX(X), RealY(CenterY) - RenderUtil.TextHeight(Scale) / 2, Opacity, Scale);
    }

    fun Share(X: Int, CenterY: Int, BarWidth: Int, Part: Double) {
        if (BarWidth < BAR_HEIGHT) return;
        val Done: Int = (BarWidth * Part).roundToInt().coerceIn(BAR_HEIGHT, BarWidth);
        Fill(X, CenterY - BAR_HEIGHT / 2, BarWidth, BAR_HEIGHT, BAR_HEIGHT / 2, ThemeUtil.BORDER);
        RainbowBar(X, CenterY, Done);
    }

    fun TextWidth(Shown: String, Size: Float = 1.0f): Int {
        return (RenderUtil.TextWidth(Shown, RenderUtil.TextScale() * Size) / Unit).roundToInt();
    }

    fun Fit(Shown: String, Space: Int, Size: Float = 1.0f): String {
        if (TextWidth(Shown, Size) <= Space) return Shown;
        val Kept: Int = (Shown.length downTo 1).firstOrNull {
            Length: Int -> TextWidth(Shown.take(Length).trimEnd() + ELLIPSIS, Size) <= Space;
        } ?: 0;
        return Shown.take(Kept).trimEnd() + ELLIPSIS;
    }

    fun Card(X: Int, Y: Int, CardWidth: Int, Height: Int, Border: Int = ThemeUtil.BORDER, Color: Int = ThemeUtil.CARD) {
        RenderUtil.RoundedBox(Graphics, RealX(X), RealY(Y), RealX(X + CardWidth), RealY(Y + Height), RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(Border, Opacity), RenderUtil.WithAlpha(Color, Opacity));
    }

    fun Button(X: Int, Y: Int, ButtonWidth: Int, Height: Int, Selected: Boolean, Press: () -> kotlin.Unit) {
        val Over: Boolean = Hovered(X, Y, ButtonWidth, Height);
        val Border: Int = if (Over) ThemeUtil.HOVER_BORDER else ThemeUtil.BORDER;
        Card(X, Y, ButtonWidth, Height, if (Selected) ThemeUtil.ACCENT else Border, if (Selected || Over) ThemeUtil.HOVER_SURFACE else ThemeUtil.CARD);
        if (Over) Picked = {
            Press();
            null;
        };
    }

    fun Message(Shown: String): Int {
        Text(Shown, (Width - TextWidth(Shown)) / 2, Height / 2, ThemeUtil.MUTED_FOREGROUND);
        return Height;
    }

    fun Fill(X: Int, Y: Int, FillWidth: Int, Height: Int, Radius: Int, Color: Int) {
        RenderUtil.RoundedFill(Graphics, RealX(X), RealY(Y), RealX(X + FillWidth), RealY(Y + Height), RenderUtil.ScalePixels(Radius), RenderUtil.WithAlpha(Color, Opacity));
    }

    fun Heading(Shown: String, Y: Int): Int {
        val CenterY: Int = Y + HEADING_HEIGHT / 2;
        Fill(0, CenterY - MARKER_HEIGHT / 2, MARKER_WIDTH, MARKER_HEIGHT, MARKER_WIDTH / 2, ThemeUtil.RING);
        Text(Shown, MARKER_WIDTH + GAP, CenterY);
        return Y + HEADING_HEIGHT;
    }

    fun <T> Grid(Values: List<T>, Columns: Int, Height: Int, Y: Int, DrawCell: (T, Int, Int, Int) -> kotlin.Unit): Int {
        Values.forEachIndexed {
            Index: Int, Value: T ->
            val Column: Int = Index % Columns;
            val CellLeft: Int = (Width + GAP) * Column / Columns;
            DrawCell(Value, CellLeft, Y + (Height + GAP) * (Index / Columns), (Width + GAP) * (Column + 1) / Columns - GAP - CellLeft);
        };
        return Y + (Height + GAP) * ((Values.size + Columns - 1) / Columns);
    }

    fun LevelText(Shown: String, Right: Int, CenterY: Int, Progress: LevelProgress) {
        if (Progress.Complete) {
            Rainbow(Shown, Right - TextWidth(Shown), CenterY);
            return;
        }
        TextRight(Shown, Right, CenterY, if (Progress.Maxed) GOLD else ThemeUtil.FOREGROUND);
    }

    private fun RainbowBar(X: Int, CenterY: Int, BarWidth: Int) {
        val BarTop: Int = CenterY - BAR_HEIGHT / 2;
        RainbowUtil.Bar(Graphics, RealX(X), RealY(BarTop), RealX(X + BarWidth), RealY(BarTop + BAR_HEIGHT), Opacity);
    }

    fun Bar(X: Int, CenterY: Int, BarWidth: Int, Progress: LevelProgress) {
        if (Progress.Complete) {
            RainbowBar(X, CenterY, BarWidth);
            return;
        }
        val BarTop: Int = CenterY - BAR_HEIGHT / 2;
        val Done: Int = (BarWidth * Progress.Share).roundToInt();
        Fill(X, BarTop, BarWidth, BAR_HEIGHT, BAR_HEIGHT / 2, ThemeUtil.BORDER);
        if (Done > 0) Fill(X, BarTop, maxOf(Done, BAR_HEIGHT), BAR_HEIGHT, BAR_HEIGHT / 2, if (Progress.Maxed) GOLD else ThemeUtil.RING);
    }

    fun Item(Stack: ItemStack, X: Int, Y: Int, Size: Int = ICON_SIZE) {
        RenderUtil.Item(Graphics, Stack, RealX(X), RealY(Y), RenderUtil.ScalePixels(Size), Opacity);
    }

    fun LoadIcon(Item: WorthItem) {
        if (Item.HasIcon() || IconNanos >= ICON_NANOS) return;
        val StartedAt: Long = System.nanoTime();
        Item.LoadIcon();
        IconNanos += System.nanoTime() - StartedAt;
    }

    fun Sees(Y: Int, Height: Int): Boolean {
        val Scale: Int = Minecraft.getInstance().window.guiScale;
        val Middle: Int = RealX(Width / 2) / Scale;
        return Graphics.containsPointInScissor(Middle, RealY(Y) / Scale) || Graphics.containsPointInScissor(Middle, RealY(Y + Height) / Scale);
    }

    fun PlayerTitle(Level: Int?): String {
        return if (Level == null) Player.RankColor + Player.Name else NameStyle.Title(Level, Player.RankColor, Player.Name);
    }

    fun Hidden(X: Int, Y: Int, AreaWidth: Int, Height: Int) {
        val Left: Int = X + (AreaWidth - HIDDEN_ICON - GAP - TextWidth(HIDDEN, HIDDEN_SIZE)) / 2;
        val CenterY: Int = Y + Height / 2;
        val Box: Int = RenderUtil.ScalePixels(HIDDEN_ICON);
        Card(X, Y, AreaWidth, Height);
        RenderUtil.Icon(Graphics, "warning", RealX(Left), RealY(CenterY) - Box / 2, Box, Box, HIDDEN_ICON, RenderUtil.WithAlpha(GOLD, Opacity));
        Text(HIDDEN, Left + HIDDEN_ICON + GAP, CenterY, ThemeUtil.MUTED_FOREGROUND, HIDDEN_SIZE);
    }

    fun Figure(X: Int, Y: Int, FigureWidth: Int, Height: Int, Worn: List<WorthItem?>) {
        if (Opacity < FIGURE_OPACITY) return;
        val Scale: Int = Minecraft.getInstance().window.guiScale;
        RenderUtil.EndHighResolution(Graphics);
        Player.Draw(Graphics, Box(RealX(X) / Scale, RealY(Y) / Scale, (FigureWidth * Unit / Scale).toInt(), (Height * Unit / Scale).toInt()), Worn.map(::Look));
        RenderUtil.BeginHighResolution(Graphics);
    }

    private fun Look(Piece: WorthItem?): ItemStack {
        if (Piece == null) return ItemStack.EMPTY;
        LoadIcon(Piece);
        return if (Piece.HasIcon()) Piece.Icon else ItemStack.EMPTY;
    }

    fun Compact(Name: String, Icon: ItemStack, Experience: Double, Progress: LevelProgress, X: Int, Y: Int, RowWidth: Int, Height: Int) {
        val Inner: Int = X + COMPACT_SPACE;
        val Right: Int = X + RowWidth;
        val Level: String = Progress.Level.toString();
        val NameY: Int = Y + Height / 2 - COMPACT_NAME;
        Item(Icon, X, Y + (Height - COMPACT_ICON) / 2, COMPACT_ICON);
        Text(Name, Inner, NameY);
        LevelText(Level, Right, NameY, Progress);
        Bar(Inner, Y + Height / 2 + COMPACT_BAR, Right - Inner, Progress);
        if (Hovered(X, Y, RowWidth, Height)) Hint = listOf(Detail(Experience, Progress));
    }

    fun Slot(Stack: ItemStack, Count: Int, Color: Int, X: Int, Y: Int, Size: Int, Open: (() -> WorthModal)?, Rows: () -> List<String>) {
        val Over: Boolean = Hovered(X, Y, Size, Size);
        val Inset: Int = (Size - SLOT_ICON) / 2;
        Card(X, Y, Size, Size, ARGB.srgbLerp(if (Over) 1.0f else SLOT_TINT, ThemeUtil.BORDER, Color), if (Over) ThemeUtil.HOVER_SURFACE else ThemeUtil.CARD);
        if (Stack.isEmpty) Fill(X + Size / 4, Y + Size / 4, Size / 2, Size / 2, RADIUS, ThemeUtil.BORDER) else Item(Stack, X + Inset, Y + Inset, SLOT_ICON);
        if (Count > 1) TextRight(NumberUtil.Compact(Count), X + Size - SLOT_EDGE, Y + Size - SLOT_EDGE * 2, ThemeUtil.FOREGROUND, SMALL);
        if (!Over) return;
        Hint = Rows();
        Picked = Open;
    }

    fun Explain(X: Int, Y: Int, AreaWidth: Int, Height: Int, Rows: () -> List<String>) {
        if (Hovered(X, Y, AreaWidth, Height)) Hint = Rows();
    }

    private fun Hovered(X: Int, Y: Int, AreaWidth: Int, Height: Int): Boolean {
        return MouseX >= RealX(X) && MouseX < RealX(X + AreaWidth) && MouseY >= RealY(Y) && MouseY < RealY(Y + Height);
    }

    fun Detail(Experience: Double, Progress: LevelProgress): String {
        if (Progress.Maxed) return NumberUtil.Short(Experience) + " XP";
        return NumberUtil.Short(Progress.Current) + " / " + NumberUtil.Short(Progress.Needed) + " XP";
    }

    private fun RealX(X: Int): Int {
        return Left + (X * Unit).roundToInt();
    }

    private fun RealY(Y: Int): Int {
        return Top + (Y * Unit).roundToInt();
    }
}
