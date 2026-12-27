package dev.sirplancake.client.hud.chat;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.hud.HUDElement;
import dev.sirplancake.client.hud.PanelHUD;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import dev.sirplancake.client.screen.GUIEditScreen;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.MouseButtonEvent;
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
    private const val START_X: Double = 0.0099;
    private const val START_Y: Double = 0.9812;
    private const val PERCENT: Float = 100.0f;
    private const val LINE: Float = 10.0f;
    private const val PADDING: Float = 5.0f;
    private const val RADIUS: Float = 5.0f;
    private const val INPUT_HEIGHT: Float = 16.0f;
    private const val LABEL_GAP: Float = 5.0f;
    private const val HINT_GAP: Float = 7.0f;
    private const val CAP_HEIGHT: Float = 7.0f;
    private const val DIVIDER: Int = 0x1FFFFFFF;
    private const val NOTICE_MILLISECONDS: Long = 1200;
    private const val MARK_MILLISECONDS: Long = 1800;
    private const val SEARCH_LABEL: String = "Search";
    private const val SEARCH_HINT: String = "Type to find messages";
    private const val NOTHING: String = "No messages here yet";
    private const val NOT_FOUND: String = "No messages found";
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
    private var Revealed: Float = 0.0f;
    private var Newest: GuiMessage.Line? = null;
    private var LastFrame: Long = System.nanoTime();
    private var Layout: List<Any> = listOf();
    private var Drawn: List<GuiMessage.Line> = listOf();
    private var Notice: String = "";
    private var NoticeUntil: Long = 0;
    private var Marked: GuiMessage? = null;
    private var MarkedUntil: Long = 0;
    private var PillShown: Boolean = false;

    override val ID: String = "custom_chat";
    override val Label: String = "Chat";
    override var X: Double = START_X;
    override var Y: Double = START_Y;
    override var Size: Int
        get() = CustomChatModule.TextSize.Value;
        set(Value) {
            CustomChatModule.TextSize.Value = Value.coerceIn(Sizes);
        }
    override val Sizes: IntRange = CustomChatModule.MIN_SIZE..CustomChatModule.MAX_SIZE;
    override val Resizable: Boolean = true;

    override fun Editable(): Boolean {
        return CustomChatModule.Enabled;
    }

    override fun Visible(): Boolean {
        return false;
    }

    override fun Bounds(): IntArray {
        return intArrayOf(TextWidth() + Scaled(PADDING) * 2, BoxHeight(OpenLines()) + HeaderHeight() + Scaled(INPUT_HEIGHT));
    }

    private fun Untouched(): Boolean {
        return X == START_X && Y == START_Y;
    }

    override fun Left(): Int {
        return if (Untouched()) RenderUtil.ScalePixels(PanelHUD.MARGIN) else super.Left();
    }

    override fun Top(): Int {
        val Screen: Int = Minecraft.getInstance().window.height;
        val Tall: Int = Bounds()[1];
        val Bottom: Int = if (Untouched()) Screen - RenderUtil.ScalePixels(PanelHUD.MARGIN) else (Y * Screen).roundToInt();
        return (Bottom - Tall).coerceIn(0, maxOf(0, Screen - Tall));
    }

    override fun Move(Left: Int, Top: Int) {
        val Screen: Window = Minecraft.getInstance().window;
        val Bounds: IntArray = Bounds();
        X = Left.coerceIn(0, maxOf(0, Screen.width - Bounds[0])).toDouble() / Screen.width;
        Y = (Top.coerceIn(0, maxOf(0, Screen.height - Bounds[1])) + Bounds[1]).toDouble() / Screen.height;
    }

    override fun Resize(Width: Int, Height: Int) {
        val Wide: Int = ((Width - Scaled(PADDING) * 2) / Unit()).roundToInt();
        val Lines: Int = ((Height - Scaled(PADDING) * 2 - HeaderHeight() - Scaled(INPUT_HEIGHT)).toFloat() / LineHeight()).roundToInt();
        CustomChatModule.Width.Value = Wide.coerceIn(CustomChatModule.MIN_WIDTH, CustomChatModule.MAX_WIDTH);
        CustomChatModule.OpenLines.Value = Lines.coerceIn(CustomChatModule.MIN_LINES, CustomChatModule.MAX_LINES);
    }

    override fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        Preview(Graphics, Left, Top);
    }

    override fun Preview(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        val Game: Minecraft = Minecraft.getInstance();
        val Bounds: IntArray = Bounds();
        val Right: Int = Left + Bounds[0];
        val Bottom: Int = Top + Bounds[1] - Scaled(INPUT_HEIGHT);
        DrawPanel(Graphics, Left, Top, Right, Top + Bounds[1], 1.0f);
        if (CustomChatModule.Tabs.Value) ChatTabs.Draw(Graphics, Left, Top, Right, -1, -1, 1.0f, 0.0f);
        DrawInput(Graphics, Left, Bottom, Right, 1.0f);
        val Renderer: ActiveTextCollector = Graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.NONE);
        val Lines: List<FormattedCharSequence> = SAMPLES.flatMap {
            Sample: String -> Game.font.split(Component.literal(Sample), WrapWidth());
        }.takeLast(OpenLines());
        Lines.asReversed().forEachIndexed {
            Index: Int, Line: FormattedCharSequence ->
            val LineTop: Float = (Bottom - Scaled(PADDING) - (Index + 1) * LineHeight()).toFloat();
            DrawLine(Renderer, Graphics.pose(), Renderer.defaultParameters(), Line, Left + Scaled(PADDING), LineTop, 1.0f);
        };
    }

    @JvmStatic
    fun Sync(Messages: MutableList<GuiMessage>): Boolean {
        val Enabled: Boolean = CustomChatModule.Enabled;
        val Added: Boolean = Enabled && ChatHistory.Load(Messages);
        val Current: List<Any> = if (Enabled) listOf(WrapWidth(), ChatSpam.Active(), Viewed(), Query()) else listOf();
        val Changed: Boolean = Added || Layout != Current;
        Layout = Current;
        if (Changed) Minecraft.getInstance().gui.hud.chat.rescaleChat();
        return Enabled;
    }

    @JvmStatic
    fun Shows(Message: GuiMessage): Boolean {
        if (!CustomChatModule.Enabled) return true;
        val Text: String = HypixelUtil.Clean(Message.content().string);
        return !ChatSpam.Hides(Text) && Viewed().Matches(Text) && Text.contains(Query(), true);
    }

    @JvmStatic
    fun WrapWidth(): Int {
        val Free: Int = Minecraft.getInstance().window.width - Scaled(PADDING) * 2;
        return minOf(CustomChatModule.Width.Value, maxOf(CustomChatModule.MIN_WIDTH, (Free / Unit()).toInt()));
    }

    @JvmStatic
    fun PageLines(Focused: Boolean): Int {
        return if (Focused || ChatPeek.IsPeeking()) OpenLines() else CustomChatModule.ClosedLines.Value;
    }

    @JvmStatic
    fun DrawChat(Graphics: GuiGraphicsExtractor, Lines: List<GuiMessage.Line>, Scroll: Int, Unread: Boolean, Focused: Boolean, Insertions: Boolean) {
        val Game: Minecraft = Minecraft.getInstance();
        if (Game.gui.screen() is GUIEditScreen) return;
        val Seconds: Float = AnimationUtil.SecondsSince(LastFrame);
        LastFrame = System.nanoTime();
        val Whole: Boolean = Focused || ChatPeek.IsPeeking();
        Drawn = Lines;
        if (Focused) ChatChannels.Read();
        Follow(Lines, Scroll);
        View = Ease(View, Scroll.toFloat(), SLIDE_RATE, Seconds);
        Opened = Ease(Opened, if (Focused) 1.0f else 0.0f, OPEN_RATE, Seconds);
        Revealed = Ease(Revealed, if (Whole) 1.0f else 0.0f, OPEN_RATE, Seconds);
        val Ages: (GuiMessage.Line) -> Float = {
            Line: GuiMessage.Line -> maxOf(Fade(Game.gui.hud.guiTicks - Line.addedTime()), Revealed);
        };
        val Strength: Float = maxOf(Revealed, Lines.firstOrNull()?.let(Ages) ?: 0.0f);
        val Goal: Float = if (Whole) OpenLines().toFloat() else RecentLines(Game, Lines).toFloat();
        Height = if (Strength < SETTLED) Goal else Ease(Height, Goal, OPEN_RATE, Seconds);
        if (Strength < SETTLED || Height < SETTLED) return;
        val Left: Int = Left();
        val Floor: Int = PanelBottom(false);
        val Bottom: Int = Floor - (Scaled(INPUT_HEIGHT) * Opened).roundToInt();
        val Top: Int = Bottom - Scaled(PADDING) * 2 - (Height * LineHeight()).roundToInt();
        val Header: Int = Top - (HeaderHeight() * Opened).roundToInt();
        val Right: Int = Left + Bounds()[0];
        RenderUtil.BeginHighResolution(Graphics);
        DrawPanel(Graphics, Left, Header, Right, Floor, Strength);
        if (Focused && CustomChatModule.Tabs.Value) ChatTabs.Draw(Graphics, Left, Header, Right, MouseX(), MouseY(), Opened, Seconds);
        if (Focused) DrawInput(Graphics, Left, Bottom, Right, Opened);
        if (Whole && Lines.isEmpty()) DrawEmpty(Graphics, Game, (Left + Right) / 2, (Top + Bottom) / 2);
        Graphics.enableScissor(Left, Top + Scaled(PADDING), Right, Bottom - Scaled(PADDING));
        if (Focused) DrawMarked(Graphics, Lines, Left, Right, Bottom);
        if (Focused && CustomChatModule.Highlight.Value && !ChatMenu.IsOpen()) DrawHovered(Graphics, Lines, Left, Right, Bottom);
        DrawLines(Graphics, Game, Lines, Left, Bottom, Focused, Insertions, Ages);
        Graphics.disableScissor();
        if (Whole) DrawScrollbar(Graphics, Lines.size, Top, Right, Bottom);
        PillShown = Whole && Unread && Scroll > 0;
        val Told: Boolean = System.currentTimeMillis() < NoticeUntil;
        if (Whole && (Told || PillShown)) DrawPill(Graphics, Game, if (Told) Notice else UNREAD, Right, Bottom);
        RenderUtil.EndHighResolution(Graphics);
    }

    fun Notify(Text: String) {
        Notice = Text;
        NoticeUntil = System.currentTimeMillis() + NOTICE_MILLISECONDS;
    }

    fun Reveal(Message: GuiMessage) {
        val Chat: ChatComponent = Minecraft.getInstance().gui.hud.chat;
        ChatInput.EndSearch();
        ChatChannels.Select(ChatChannel.ALL);
        Layout = listOf(WrapWidth(), ChatSpam.Active(), Viewed(), Query());
        Chat.rescaleChat();
        val Index: Int = Drawn.indexOfFirst {
            Line: GuiMessage.Line -> Line.parent() === Message;
        };
        Chat.scrollChat(maxOf(0, Index - OpenLines() / 2));
        Marked = Message;
        MarkedUntil = System.currentTimeMillis() + MARK_MILLISECONDS;
    }

    @JvmStatic
    fun Click(Event: MouseButtonEvent): Boolean {
        if (!CustomChatModule.Enabled) return false;
        val PointX: Int = RenderUtil.ToRealPixels(Event.x());
        val PointY: Int = RenderUtil.ToRealPixels(Event.y());
        if (ChatMenu.IsOpen()) {
            ChatMenu.Click(PointX, PointY);
            return true;
        }
        if (Event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            ChatMenu.Open(MessageAt(PointX, PointY) ?: return false, PointX, PointY);
            return true;
        }
        if (Event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (CustomChatModule.Tabs.Value && PointY in Top()..<Top() + HeaderHeight() && ChatTabs.Click(Left(), Left() + Bounds()[0], PointX)) return true;
        if (!PillShown || !OverPill(PointX, PointY)) return false;
        Minecraft.getInstance().gui.hud.chat.resetChatScroll();
        return true;
    }

    @JvmStatic
    fun DrawMenu(Graphics: GuiGraphicsExtractor) {
        if (!CustomChatModule.Enabled || !ChatMenu.IsOpen()) return;
        Graphics.nextStratum();
        RenderUtil.BeginHighResolution(Graphics);
        ChatMenu.Draw(Graphics, MouseX(), MouseY());
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun OverPill(PointX: Int, PointY: Int): Boolean {
        val Right: Int = Left() + Bounds()[0] - Scaled(PADDING) * 2;
        val Bottom: Int = PanelBottom(true) - Scaled(PADDING);
        return PointX in Right - PillHalf(UNREAD) * 2..<Right && PointY in Bottom - Scaled(PILL_HEIGHT)..<Bottom;
    }

    @JvmStatic
    fun Capture(Collector: ActiveTextCollector, Lines: List<GuiMessage.Line>) {
        val Pixel: Float = 1.0f / Minecraft.getInstance().window.guiScale;
        val Bottom: Int = PanelBottom(true);
        val Tall: Int = BoxHeight(OpenLines());
        val Area: ScreenRectangle = ScreenRectangle((Left() * Pixel).toInt(), ((Bottom - Tall) * Pixel).toInt(), (Bounds()[0] * Pixel).toInt(), (Tall * Pixel).toInt());
        val Pose: Matrix3x2f = Matrix3x2f().scale(Pixel, Pixel);
        val Parameters: ActiveTextCollector.Parameters = ActiveTextCollector.Parameters(Pose, 1.0f, Area);
        for (Index: Int in VisibleRows(Lines.size)) {
            DrawLine(Collector, Pose, Parameters, Lines[Index].content(), Left() + Scaled(PADDING), RowTop(Index, Bottom), 1.0f);
        }
    }

    private fun DrawLines(Graphics: GuiGraphicsExtractor, Game: Minecraft, Lines: List<GuiMessage.Line>, Left: Int, Bottom: Int, Focused: Boolean, Insertions: Boolean, Ages: (GuiMessage.Line) -> Float) {
        val Effects: GuiGraphicsExtractor.HoveredTextEffects = if (Focused && !ChatMenu.IsOpen()) GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR else GuiGraphicsExtractor.HoveredTextEffects.NONE;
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

    private fun DrawHovered(Graphics: GuiGraphicsExtractor, Lines: List<GuiMessage.Line>, Left: Int, Right: Int, Bottom: Int) {
        val Hovered: GuiMessage = MessageAt(MouseX(), MouseY()) ?: return;
        DrawMark(Graphics, Lines, Hovered, Left, Right, Bottom);
    }

    private fun DrawMarked(Graphics: GuiGraphicsExtractor, Lines: List<GuiMessage.Line>, Left: Int, Right: Int, Bottom: Int) {
        val Message: GuiMessage = Marked ?: return;
        if (System.currentTimeMillis() < MarkedUntil) DrawMark(Graphics, Lines, Message, Left, Right, Bottom) else Marked = null;
    }

    private fun DrawMark(Graphics: GuiGraphicsExtractor, Lines: List<GuiMessage.Line>, Hovered: GuiMessage, Left: Int, Right: Int, Bottom: Int) {
        val Rows: List<Int> = Lines.indices.filter {
            Row: Int -> Lines[Row].parent() === Hovered;
        };
        if (Rows.isEmpty()) return;
        val Margin: Int = Scaled(PADDING) / 4;
        val RowsTop: Int = RowTop(Rows.last(), Bottom).roundToInt();
        val RowsBottom: Int = RowTop(Rows.first() - 1, Bottom).roundToInt();
        RenderUtil.RoundedFill(Graphics, Left + Margin, RowsTop, Right - Scaled(PADDING), RowsBottom, Scaled(RADIUS) / 2, HOVER);
        RenderUtil.RoundedFill(Graphics, Left + Margin, RowsTop, Left + Margin + Scaled(SCROLLBAR), RowsBottom, Scaled(SCROLLBAR) / 2, CustomChatModule.Accent.Value);
    }

    private fun DrawScrollbar(Graphics: GuiGraphicsExtractor, Total: Int, Top: Int, Right: Int, Bottom: Int) {
        val Page: Int = OpenLines();
        if (Total <= Page) return;
        val Wide: Int = Scaled(SCROLLBAR);
        val BarLeft: Int = Right - (Scaled(PADDING) + Wide) / 2;
        val TrackTop: Int = Top + Scaled(PADDING);
        val Track: Int = Bottom - Scaled(PADDING) - TrackTop;
        if (Track <= 0) return;
        val Thumb: Int = maxOf(Scaled(SHORTEST_THUMB), Track * Page / Total).coerceAtMost(Track);
        val Progress: Float = (View / (Total - Page)).coerceIn(0.0f, 1.0f);
        val ThumbTop: Int = TrackTop + ((Track - Thumb) * (1.0f - Progress)).roundToInt();
        RenderUtil.RoundedFill(Graphics, BarLeft, TrackTop, BarLeft + Wide, TrackTop + Track, Wide / 2, RenderUtil.WithAlpha(TRACK, Revealed));
        RenderUtil.RoundedFill(Graphics, BarLeft, ThumbTop, BarLeft + Wide, ThumbTop + Thumb, Wide / 2, RenderUtil.WithAlpha(CustomChatModule.Accent.Value, Revealed));
    }

    private fun DrawPill(Graphics: GuiGraphicsExtractor, Game: Minecraft, Label: String, Right: Int, Bottom: Int) {
        val Half: Int = PillHalf(Label);
        val Tall: Int = Scaled(PILL_HEIGHT);
        val PillTop: Int = Bottom - Scaled(PADDING) - Tall;
        val Center: Int = Right - Scaled(PADDING) * 2 - Half;
        RenderUtil.RoundedFill(Graphics, Center - Half, PillTop, Center + Half, PillTop + Tall, Tall / 2, RenderUtil.WithAlpha(CustomChatModule.Accent.Value, Revealed));
        RenderUtil.CenteredText(Graphics, Game.font, Label, Center.toFloat(), PillTop + Tall / 2.0f, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Revealed), Unit());
    }

    private fun PillHalf(Label: String): Int {
        return ((Minecraft.getInstance().font.width(Label) / 2.0f + PILL_PADDING) * Unit()).roundToInt();
    }

    private fun DrawInput(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Opacity: Float) {
        val Channel: ChatChannel = ChatChannels.Active();
        val Label: String = if (ChatInput.Searching) SEARCH_LABEL else ChatChannels.Label();
        val Color: Int = if (ChatInput.Searching) CustomChatModule.Accent.Value else Channel.Color;
        val Hint: String = if (ChatInput.Searching) SEARCH_HINT else ChatChannels.Hint();
        val Inset: Int = Scaled(PADDING);
        val TextTop: Int = Top + (Scaled(INPUT_HEIGHT) - Scaled(CAP_HEIGHT)) / 2;
        val TextLeft: Int = Left + Inset + RenderUtil.TextWidth(Label, Unit()) + Scaled(LABEL_GAP);
        Graphics.fill(Left + Inset, Top, Right - Inset, Top + Scaled(1.0f) / 2 + 1, RenderUtil.WithAlpha(DIVIDER, Opacity));
        RenderUtil.Text(Graphics, Label, Left + Inset, TextTop, RenderUtil.WithAlpha(Color, Opacity), Unit());
        if (ChatInput.Text().isEmpty()) RenderUtil.Text(Graphics, Hint, TextLeft + Scaled(HINT_GAP), TextTop, RenderUtil.WithAlpha(ThemeUtil.ACCENT, Opacity), Unit());
        ChatInput.Place(TextLeft, TextTop, Right - Inset, Unit());
    }

    private fun DrawEmpty(Graphics: GuiGraphicsExtractor, Game: Minecraft, CenterX: Int, CenterY: Int) {
        RenderUtil.CenteredText(Graphics, Game.font, if (Query().isEmpty()) NOTHING else NOT_FOUND, CenterX.toFloat(), CenterY.toFloat(), RenderUtil.WithAlpha(ThemeUtil.ACCENT, Revealed), Unit());
    }

    private fun Viewed(): ChatChannel {
        return if (ChatInput.IsOpen()) ChatChannels.Active() else ChatChannel.ALL;
    }

    private fun Query(): String {
        return if (ChatInput.IsOpen()) ChatInput.Query() else "";
    }

    private fun MouseX(): Int {
        val Game: Minecraft = Minecraft.getInstance();
        return (Game.mouseHandler.getScaledXPos(Game.window) * Game.window.guiScale).toInt();
    }

    private fun MouseY(): Int {
        val Game: Minecraft = Minecraft.getInstance();
        return (Game.mouseHandler.getScaledYPos(Game.window) * Game.window.guiScale).toInt();
    }

    private fun MessageAt(PointX: Int, PointY: Int): GuiMessage? {
        val Left: Int = Left();
        val Bottom: Int = PanelBottom(true);
        val High: Int = Bottom - BoxHeight(OpenLines()) + Scaled(PADDING);
        if (PointX < Left || PointX >= Left + Bounds()[0] || PointY < High || PointY >= Bottom - Scaled(PADDING)) return null;
        val Index: Int = floor((Bottom - Scaled(PADDING) - PointY) / LineHeight().toFloat() + View).toInt();
        return Drawn.getOrNull(Index)?.parent();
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

    fun Ease(Current: Float, Goal: Float, Rate: Float, Seconds: Float): Float {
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
        return First..minOf(Total - 1, First + OpenLines() + 1);
    }

    private fun RowTop(Index: Int, Bottom: Int): Float {
        return Bottom - Scaled(PADDING) - (Index + 1 - View) * LineHeight();
    }

    private fun PanelBottom(Focused: Boolean): Int {
        val Bottom: Int = Top() + Bounds()[1];
        return if (Focused) Bottom - Scaled(INPUT_HEIGHT) else Bottom;
    }

    private fun HeaderHeight(): Int {
        return if (CustomChatModule.Tabs.Value) Scaled(ChatTabs.HEIGHT) else 0;
    }

    private fun OpenLines(): Int {
        val Free: Int = Minecraft.getInstance().window.height - HeaderHeight() - Scaled(INPUT_HEIGHT) - Scaled(PADDING) * 2;
        return minOf(CustomChatModule.OpenLines.Value, maxOf(CustomChatModule.MIN_LINES, Free / LineHeight()));
    }

    private fun BoxHeight(Lines: Int): Int {
        return Lines * LineHeight() + Scaled(PADDING) * 2;
    }

    private fun TextWidth(): Int {
        return (WrapWidth() * Unit()).roundToInt();
    }

    private fun LineHeight(): Int {
        return Scaled(LINE);
    }

    fun Scaled(Value: Float): Int {
        return maxOf(1, (Value * Unit()).roundToInt());
    }

    fun Unit(): Float {
        return Minecraft.getInstance().window.guiScale * Size / PERCENT;
    }
}