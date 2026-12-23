package dev.sirplancake.client.hud;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import dev.sirplancake.client.screen.GUIEditScreen;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import kotlin.math.abs;
import kotlin.math.floor;
import kotlin.math.roundToInt;

object ChatHUD : HUDElement {
    private const val PERCENT: Float = 100.0f;
    private const val LINE: Float = 10.0f;
    private const val PADDING: Float = 5.0f;
    private const val RADIUS: Float = 5.0f;
    private const val INPUT_SPACE: Int = 17;
    private const val SCROLLBAR: Float = 2.0f;
    private const val SHORTEST_THUMB: Float = 8.0f;
    private const val PILL_HEIGHT: Float = 13.0f;
    private const val PILL_PADDING: Float = 6.0f;
    private const val SLIDE_RATE: Float = 16.0f;
    private const val OPEN_RATE: Float = 20.0f;
    private const val SETTLED: Float = 0.005f;
    private const val LONGEST_SLIDE: Int = 4;
    private const val TRACKED_LINES: Int = 100;
    private const val TICKS: Float = 20.0f;
    private const val FADE_SHARPNESS: Float = 10.0f;
    private const val HOVER: Int = 0x1CFFFFFF;
    private const val TRACK: Int = 0x18FFFFFF;
    private const val UNREAD: String = "New messages below";
    private const val DARKEST: Float = 0.1f;
    private const val OPACITY_RANGE: Float = 0.9f;
    private val SAMPLES: List<String> = listOf(
        "§7This is your chat. Drag it anywhere you like.",
        "§9Party §8> §bTeammate§f: Ready when you are!",
        "§aScroll to change the text size.",
        "§eDrag the top right corner to resize it."
    );

    private var View: Float = 0.0f;
    private var Height: Float = 0.0f;
    private var Opened: Float = 0.0f;
    private var Newest: GuiMessage.Line? = null;
    private var LastFrame: Long = System.nanoTime();
    private var Layout: Int = 0;

    override val ID: String = "custom_chat";
    override val Label: String = "Chat";
    override var X: Double = 0.0099;
    override var Y: Double = 0.9812;
    override var Size: Int
        get() = CustomChatModule.TextSize.Value;
        set(Value) {
            CustomChatModule.TextSize.Value = Value;
        }
    override val Resizable: Boolean = true;

    override fun Editable(): Boolean {
        return CustomChatModule.Enabled;
    }

    override fun Visible(): Boolean {
        return false;
    }

    override fun Bounds(): IntArray {
        return intArrayOf(TextWidth() + Scaled(PADDING) * 2, BoxHeight(CustomChatModule.OpenLines.Value));
    }

    override fun Top(): Int {
        val Screen: Int = Minecraft.getInstance().window.height;
        val Tall: Int = Bounds()[1];
        return ((Y * Screen).roundToInt() - Tall).coerceIn(0, maxOf(0, Screen - Tall));
    }

    override fun Move(Left: Int, Top: Int) {
        val Screen: Window = Minecraft.getInstance().window;
        val Bounds: IntArray = Bounds();
        X = Left.coerceIn(0, maxOf(0, Screen.width - Bounds[0])).toDouble() / Screen.width;
        Y = (Top.coerceIn(0, maxOf(0, Screen.height - Bounds[1])) + Bounds[1]).toDouble() / Screen.height;
    }

    override fun Resize(Width: Int, Height: Int) {
        val Wide: Int = ((Width - Scaled(PADDING) * 2) / Unit()).roundToInt();
        val Lines: Int = ((Height - Scaled(PADDING) * 2).toFloat() / LineHeight()).roundToInt();
        CustomChatModule.Width.Value = Wide.coerceIn(CustomChatModule.MIN_WIDTH, CustomChatModule.MAX_WIDTH);
        CustomChatModule.OpenLines.Value = Lines.coerceIn(CustomChatModule.MIN_LINES, CustomChatModule.MAX_LINES);
    }

    override fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        Preview(Graphics, Left, Top);
    }

    override fun Preview(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        val Game: Minecraft = Minecraft.getInstance();
        val Bounds: IntArray = Bounds();
        DrawPanel(Graphics, Left, Top, Left + Bounds[0], Top + Bounds[1], 1.0f);
        val Renderer: ActiveTextCollector = Graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.NONE);
        val Lines: List<FormattedCharSequence> = SAMPLES.flatMap {
            Sample: String -> Game.font.split(Component.literal(Sample), CustomChatModule.Width.Value);
        }.takeLast(CustomChatModule.OpenLines.Value);
        Lines.asReversed().forEachIndexed {
            Index: Int, Line: FormattedCharSequence ->
            val LineTop: Float = (Top + Bounds[1] - Scaled(PADDING) - (Index + 1) * LineHeight()).toFloat();
            DrawLine(Renderer, Graphics.pose(), Renderer.defaultParameters(), Line, Left + Scaled(PADDING), LineTop, 1.0f);
        };
    }

    @JvmStatic
    fun Sync(): Boolean {
        val Enabled: Boolean = CustomChatModule.Enabled;
        val Current: Int = if (Enabled) CustomChatModule.Width.Value else 0;
        val Changed: Boolean = Layout != Current;
        Layout = Current;
        if (Changed) Minecraft.getInstance().gui.hud.chat.rescaleChat();
        return Enabled;
    }

    @JvmStatic
    fun WrapWidth(): Int {
        return CustomChatModule.Width.Value;
    }

    @JvmStatic
    fun PageLines(Focused: Boolean): Int {
        return if (Focused) CustomChatModule.OpenLines.Value else CustomChatModule.ClosedLines.Value;
    }

    @JvmStatic
    fun DrawChat(Graphics: GuiGraphicsExtractor, Lines: List<GuiMessage.Line>, Scroll: Int, Unread: Boolean, Focused: Boolean, Insertions: Boolean) {
        val Game: Minecraft = Minecraft.getInstance();
        if (Game.gui.screen() is GUIEditScreen) return;
        val Seconds: Float = AnimationUtil.SecondsSince(LastFrame);
        LastFrame = System.nanoTime();
        Follow(Lines, Scroll);
        View = Ease(View, Scroll.toFloat(), SLIDE_RATE, Seconds);
        Opened = Ease(Opened, if (Focused) 1.0f else 0.0f, OPEN_RATE, Seconds);
        val Ages: (GuiMessage.Line) -> Float = {
            Line: GuiMessage.Line -> maxOf(Fade(Game.gui.hud.guiTicks - Line.addedTime()), Opened);
        };
        val Strength: Float = maxOf(Opened, Lines.firstOrNull()?.let(Ages) ?: 0.0f);
        val Goal: Float = if (Focused) CustomChatModule.OpenLines.Value.toFloat() else RecentLines(Game, Lines).toFloat();
        Height = if (Strength < SETTLED) Goal else Ease(Height, Goal, OPEN_RATE, Seconds);
        if (Strength < SETTLED || Height < SETTLED) return;
        val Left: Int = Left();
        val Bottom: Int = PanelBottom(Focused);
        val Top: Int = Bottom - Scaled(PADDING) * 2 - (Height * LineHeight()).roundToInt();
        val Right: Int = Left + Bounds()[0];
        RenderUtil.BeginHighResolution(Graphics);
        DrawPanel(Graphics, Left, Top, Right, Bottom, Strength);
        Graphics.enableScissor(Left, Top + Scaled(PADDING), Right, Bottom - Scaled(PADDING));
        if (Focused && CustomChatModule.Highlight.Value) DrawHovered(Graphics, Game, Lines, Left, Top, Right, Bottom);
        DrawLines(Graphics, Game, Lines, Left, Bottom, Focused, Insertions, Ages);
        Graphics.disableScissor();
        if (Focused) DrawScrollbar(Graphics, Lines.size, Top, Right, Bottom);
        if (Focused && Unread && Scroll > 0) DrawUnread(Graphics, Game, Right, Bottom);
        RenderUtil.EndHighResolution(Graphics);
    }

    @JvmStatic
    fun Capture(Collector: ActiveTextCollector, Lines: List<GuiMessage.Line>) {
        val Pixel: Float = 1.0f / Minecraft.getInstance().window.guiScale;
        val Bottom: Int = PanelBottom(true);
        val Tall: Int = Bounds()[1];
        val Area: ScreenRectangle = ScreenRectangle((Left() * Pixel).toInt(), ((Bottom - Tall) * Pixel).toInt(), (Bounds()[0] * Pixel).toInt(), (Tall * Pixel).toInt());
        val Pose: Matrix3x2f = Matrix3x2f().scale(Pixel, Pixel);
        val Parameters: ActiveTextCollector.Parameters = ActiveTextCollector.Parameters(Pose, 1.0f, Area);
        for (Index: Int in VisibleRows(Lines.size)) {
            DrawLine(Collector, Pose, Parameters, Lines[Index].content(), Left() + Scaled(PADDING), RowTop(Index, Bottom), 1.0f);
        }
    }

    private fun DrawLines(Graphics: GuiGraphicsExtractor, Game: Minecraft, Lines: List<GuiMessage.Line>, Left: Int, Bottom: Int, Focused: Boolean, Insertions: Boolean, Ages: (GuiMessage.Line) -> Float) {
        val Effects: GuiGraphicsExtractor.HoveredTextEffects = if (Focused) GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR else GuiGraphicsExtractor.HoveredTextEffects.NONE;
        val Renderer: ActiveTextCollector = Graphics.textRenderer(Effects) {
            Hovered: Style -> if (Insertions && Hovered.insertion != null) Graphics.requestCursor(CursorTypes.POINTING_HAND);
        };
        val Parameters: ActiveTextCollector.Parameters = Renderer.defaultParameters();
        val Opacity: Float = Game.options.chatOpacity().get().toFloat() * OPACITY_RANGE + DARKEST;
        for (Index: Int in VisibleRows(Lines.size)) {
            val Entering: Float = (1.0f - (View - Index)).coerceIn(0.0f, 1.0f);
            val Alpha: Float = Ages(Lines[Index]) * Opacity * Entering;
            if (Alpha > SETTLED) DrawLine(Renderer, Graphics.pose(), Parameters, Lines[Index].content(), Left + Scaled(PADDING), RowTop(Index, Bottom), Alpha);
        }
    }

    private fun DrawLine(Renderer: ActiveTextCollector, Base: Matrix3x2fc, Parameters: ActiveTextCollector.Parameters, Line: FormattedCharSequence, Left: Int, Top: Float, Alpha: Float) {
        val Inset: Int = Scaled(1.0f);
        val Pose: Matrix3x2f = Matrix3x2f(Base).translate(Left.toFloat(), Top.roundToInt().toFloat() + Inset).scale(Unit(), Unit());
        Renderer.accept(TextAlignment.LEFT, 0, 0, Parameters.withPose(Pose).withOpacity(Alpha), Line);
    }

    private fun DrawPanel(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Bottom: Int, Strength: Float) {
        RenderUtil.RoundedFill(Graphics, Left, Top, Right, Bottom, Scaled(RADIUS), RenderUtil.WithAlpha(CustomChatModule.Background.Value, Strength));
    }

    private fun DrawHovered(Graphics: GuiGraphicsExtractor, Game: Minecraft, Lines: List<GuiMessage.Line>, Left: Int, Top: Int, Right: Int, Bottom: Int) {
        val Screen: Window = Game.window;
        val MouseX: Double = Game.mouseHandler.getScaledXPos(Screen) * Screen.guiScale;
        val MouseY: Double = Game.mouseHandler.getScaledYPos(Screen) * Screen.guiScale;
        if (MouseX < Left || MouseX >= Right || MouseY < Top + Scaled(PADDING) || MouseY >= Bottom - Scaled(PADDING)) return;
        val Index: Int = floor((Bottom - Scaled(PADDING) - MouseY) / LineHeight() + View).toInt();
        val Hovered: GuiMessage = Lines.getOrNull(Index)?.parent() ?: return;
        val Rows: List<Int> = Lines.indices.filter {
            Row: Int -> Lines[Row].parent() === Hovered;
        };
        val Margin: Int = Scaled(PADDING) / 4;
        val RowsTop: Int = RowTop(Rows.last(), Bottom).roundToInt();
        val RowsBottom: Int = RowTop(Rows.first() - 1, Bottom).roundToInt();
        RenderUtil.RoundedFill(Graphics, Left + Margin, RowsTop, Right - Scaled(PADDING), RowsBottom, Scaled(RADIUS) / 2, HOVER);
        RenderUtil.RoundedFill(Graphics, Left + Margin, RowsTop, Left + Margin + Scaled(SCROLLBAR), RowsBottom, Scaled(SCROLLBAR) / 2, CustomChatModule.Accent.Value);
    }

    private fun DrawScrollbar(Graphics: GuiGraphicsExtractor, Total: Int, Top: Int, Right: Int, Bottom: Int) {
        val Page: Int = CustomChatModule.OpenLines.Value;
        if (Total <= Page) return;
        val Wide: Int = Scaled(SCROLLBAR);
        val BarLeft: Int = Right - (Scaled(PADDING) + Wide) / 2;
        val TrackTop: Int = Top + Scaled(PADDING);
        val Track: Int = Bottom - Scaled(PADDING) - TrackTop;
        if (Track <= 0) return;
        val Thumb: Int = maxOf(Scaled(SHORTEST_THUMB), Track * Page / Total).coerceAtMost(Track);
        val Progress: Float = (View / (Total - Page)).coerceIn(0.0f, 1.0f);
        val ThumbTop: Int = TrackTop + ((Track - Thumb) * (1.0f - Progress)).roundToInt();
        RenderUtil.RoundedFill(Graphics, BarLeft, TrackTop, BarLeft + Wide, TrackTop + Track, Wide / 2, RenderUtil.WithAlpha(TRACK, Opened));
        RenderUtil.RoundedFill(Graphics, BarLeft, ThumbTop, BarLeft + Wide, ThumbTop + Thumb, Wide / 2, RenderUtil.WithAlpha(CustomChatModule.Accent.Value, Opened));
    }

    private fun DrawUnread(Graphics: GuiGraphicsExtractor, Game: Minecraft, Right: Int, Bottom: Int) {
        val Half: Int = ((Game.font.width(UNREAD) / 2.0f + PILL_PADDING) * Unit()).roundToInt();
        val Tall: Int = Scaled(PILL_HEIGHT);
        val PillTop: Int = Bottom - Scaled(PADDING) - Tall;
        val Center: Int = Right - Scaled(PADDING) * 2 - Half;
        RenderUtil.RoundedFill(Graphics, Center - Half, PillTop, Center + Half, PillTop + Tall, Tall / 2, RenderUtil.WithAlpha(CustomChatModule.Accent.Value, Opened));
        RenderUtil.CenteredText(Graphics, Game.font, UNREAD, Center.toFloat(), PillTop + Tall / 2.0f, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opened), Unit());
    }

    private fun Follow(Lines: List<GuiMessage.Line>, Scroll: Int) {
        val First: GuiMessage.Line? = Lines.firstOrNull();
        val Previous: GuiMessage.Line? = Newest;
        if (First === Previous) return;
        Newest = First;
        val Added: Int = Lines.take(TRACKED_LINES).indexOfFirst {
            Line: GuiMessage.Line -> Line === Previous;
        };
        if (Added < 0) View = Scroll.toFloat() else View += if (Scroll > 0) Added else minOf(Added, LONGEST_SLIDE);
    }

    private fun Ease(Current: Float, Goal: Float, Rate: Float, Seconds: Float): Float {
        if (!CustomChatModule.Animations.Value || abs(Goal - Current) < SETTLED) return Goal;
        return AnimationUtil.Approach(Current, Goal, Rate, Seconds);
    }

    private fun Fade(Age: Int): Float {
        val Left: Float = ((1.0f - Age / (CustomChatModule.Seconds.Value * TICKS)) * FADE_SHARPNESS).coerceIn(0.0f, 1.0f);
        return Left * Left;
    }

    private fun RecentLines(Game: Minecraft, Lines: List<GuiMessage.Line>): Int {
        return Lines.take(CustomChatModule.ClosedLines.Value).count {
            Line: GuiMessage.Line -> Fade(Game.gui.hud.guiTicks - Line.addedTime()) > SETTLED;
        };
    }

    private fun VisibleRows(Total: Int): IntRange {
        val First: Int = maxOf(0, floor(View).toInt());
        return First..minOf(Total - 1, First + CustomChatModule.OpenLines.Value + 1);
    }

    private fun RowTop(Index: Int, Bottom: Int): Float {
        return Bottom - Scaled(PADDING) - (Index + 1 - View) * LineHeight();
    }

    private fun PanelBottom(Focused: Boolean): Int {
        val Screen: Window = Minecraft.getInstance().window;
        val Bottom: Int = Top() + Bounds()[1];
        return if (Focused) minOf(Bottom, Screen.height - INPUT_SPACE * Screen.guiScale) else Bottom;
    }

    private fun BoxHeight(Lines: Int): Int {
        return Lines * LineHeight() + Scaled(PADDING) * 2;
    }

    private fun TextWidth(): Int {
        return (CustomChatModule.Width.Value * Unit()).roundToInt();
    }

    private fun LineHeight(): Int {
        return Scaled(LINE);
    }

    private fun Scaled(Value: Float): Int {
        return maxOf(1, (Value * Unit()).roundToInt());
    }

    private fun Unit(): Float {
        return Minecraft.getInstance().window.guiScale * Size / PERCENT;
    }
}