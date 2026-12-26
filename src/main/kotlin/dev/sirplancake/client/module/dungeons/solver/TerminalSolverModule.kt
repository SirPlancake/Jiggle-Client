package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.Terminals;
import dev.sirplancake.client.util.hypixel.Terminals.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import java.lang.ref.WeakReference;

object TerminalSolverModule : Module {
    private class Layout(val Left: Int, val Top: Int, val Right: Int, val Bottom: Int, private val GridLeft: Int, private val GridTop: Int, val Cell: Int, private val Pitch: Int, val Cells: Map<Int, IntArray>) {
        fun X(Slot: Int): Int {
            return GridLeft + (Cells[Slot]?.get(0) ?: 0) * Pitch;
        }

        fun Y(Slot: Int): Int {
            return GridTop + (Cells[Slot]?.get(1) ?: 0) * Pitch;
        }

        fun Contains(Slot: Int, PointX: Int, PointY: Int): Boolean {
            return PointX >= X(Slot) && PointX < X(Slot) + Cell && PointY >= Y(Slot) && PointY < Y(Slot) + Cell;
        }
    }

    private const val CELL: Int = 64;
    private const val GAP: Int = 6;
    private const val PADDING: Int = 20;
    private const val TITLE_GAP: Int = 12;
    private const val CELL_RADIUS: Int = 10;
    private const val PANEL_RADIUS: Int = 18;
    private const val ITEM_SIZE: Int = 16;
    private const val ITEM_PIXELS: Int = 42;
    private const val PRESS_INSET: Int = 4;
    private const val NUMBER_GROWTH: Float = 2.0f;
    private const val OPAQUE: Int = 0xFF000000.toInt();
    private const val RGB: Int = 0xFFFFFF;
    private const val EMPTY_OPACITY: Float = 0.5f;
    private const val HOVER_EDGE: Float = 0.6f;
    private const val PREDICT_MILLIS: Long = 1000L;
    private const val PER_LINE: Int = 7;
    private const val OPEN_SECONDS: Float = 0.16f;
    private const val OPEN_SCALE: Float = 0.94f;
    private const val HOVER_RATE: Float = 20.0f;
    private const val PANEL_RATE: Float = 18.0f;
    private const val PRESS_SECONDS: Float = 0.12f;

    override val ID: String = "terminal_solver";
    override val Name: String = "Terminal Solver";
    override val Description: String = "Shows Floor 7 terminals as a clean grid of what to click.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;
    private val CurrentColor: IntSetting = IntSetting("current_color", 0xFF22C55E.toInt());
    private val NextColor: IntSetting = IntSetting("next_color", 0xFFEAB308.toInt());
    private val ThirdColor: IntSetting = IntSetting("third_color", 0xFFF97316.toInt());
    private val BlockWrong: BooleanSetting = BooleanSetting("block_wrong", false);
    private val Animations: BooleanSetting = BooleanSetting("animations", true);
    private val HideItems: BooleanSetting = BooleanSetting("hide_items", false);
    override val Stored: List<Setting<*>> = listOf(CurrentColor, NextColor, ThirdColor, BlockWrong, Animations, HideItems);

    private var Hovered: Int = -1;
    private var ShownMenu: WeakReference<AbstractContainerMenu> = WeakReference(null);
    private val Packed: MutableMap<Int, IntArray> = linkedMapOf();
    private var OpenedAt: Long = 0L;
    private var LastFrame: Long = 0L;
    private var Panel: FloatArray? = null;
    private val Hovers: MutableMap<Int, Float> = mutableMapOf();
    private val Presses: MutableMap<Int, Long> = mutableMapOf();

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Colors" to listOf(
            Color("Current", CurrentColor),
            Color("Next", NextColor),
            Color("Third", ThirdColor)
        ), "Look" to listOf(
            SettingRows.Toggle("Animations", Animations),
            SettingRows.Toggle("Hide Items", HideItems)
        ), "Clicks" to listOf(
            Fixed("Block Wrong Clicks", SwitchWidget(BlockWrong.Value) {
                Value: Boolean -> BlockWrong.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT).Danger()
        ));
    }

    private fun Color(Label: String, Option: IntSetting): SettingRow {
        return Fixed(Label, ColorWidget(Option.Value) {
            Value: Int -> Option.Value = Value;
        }, ColorWidget.WIDTH, ColorWidget.HEIGHT);
    }

    @JvmStatic
    fun Handles(Open: Screen): Boolean {
        if (!Enabled || !Terminals.Allowed() || Open !is AbstractContainerScreen<*>) return false;
        return Terminals.KindOf(Open) != Kind.NONE;
    }

    fun HoveredSlot(Open: Screen): Int? {
        return if (Handles(Open)) Hovered else null;
    }

    @JvmStatic
    fun Draw(Open: Screen, Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (Open !is AbstractContainerScreen<*>) return;
        val Text: Font = Minecraft.getInstance().font;
        val Menu: AbstractContainerMenu = Open.menu;
        val Type: Kind = Terminals.KindOf(Open);
        val Title: String = Terminals.TitleOf(Open);
        val Sent: Map<Int, Int> = Terminals.PREDICTOR.Sent(Menu, PREDICT_MILLIS);
        val Answers: Map<Int, Terminals.Click> = Terminals.Answers(Menu, Type, Title, Sent).associateBy {
            Each: Terminals.Click -> Each.Slot;
        };
        val Order: List<Int> = if (Type == Kind.NUMBERS) Terminals.NumberOrder(Menu, Sent.keys) else listOf();
        val Melody: Int = if (Type == Kind.MELODY) Terminals.MelodyButton(Menu) else -1;
        val Grid: Layout = Layout(Open);
        val RealX: Int = RenderUtil.ToRealPixels(MouseX.toDouble());
        val RealY: Int = RenderUtil.ToRealPixels(MouseY.toDouble());
        val Seconds: Float = if (Animations.Value) AnimationUtil.SecondsSince(LastFrame).coerceAtMost(1.0f) else Float.POSITIVE_INFINITY;
        LastFrame = System.nanoTime();
        val Opening: Float = if (Animations.Value) AnimationUtil.EaseOutCubic(AnimationUtil.SecondsSince(OpenedAt) / OPEN_SECONDS) else 1.0f;
        Graphics.fill(0, 0, Graphics.guiWidth(), Graphics.guiHeight(), RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Opening));
        val Box: FloatArray = SmoothPanel(Grid, Seconds);
        val CenterX: Float = (Box[0] + Box[2]) / 2.0f;
        val CenterY: Float = (Box[1] + Box[3]) / 2.0f;
        val Scale: Float = OPEN_SCALE + (1.0f - OPEN_SCALE) * Opening;
        val TextScale: Float = RenderUtil.TextScale();
        RenderUtil.BeginHighResolution(Graphics);
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(CenterX, CenterY);
        Graphics.pose().scale(Scale, Scale);
        Graphics.pose().translate(-CenterX, -CenterY);
        RenderUtil.RoundedBox(Graphics, Box[0].toInt(), Box[1].toInt(), Box[2].toInt(), Box[3].toInt(), RenderUtil.ScalePixels(PANEL_RADIUS), ThemeUtil.BORDER, ThemeUtil.CARD);
        RenderUtil.CenteredText(Graphics, Text, Title, CenterX, Grid.Top + RenderUtil.ScalePixels(PADDING) + RenderUtil.TextHeight(TextScale) / 2.0f, ThemeUtil.FOREGROUND, TextScale);
        Hovered = -1;
        for (Slot: Int in Grid.Cells.keys) {
            val Over: Boolean = Grid.Contains(Slot, RealX, RealY);
            if (Over) Hovered = Slot;
            DrawCell(Graphics, Text, Type, Menu.getSlot(Slot).item, Slot, Grid.X(Slot), Grid.Y(Slot), Grid.Cell, Answers[Slot], Order.indexOf(Slot), Slot == Melody, Over, Seconds);
        }
        Graphics.pose().popMatrix();
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun SmoothPanel(Grid: Layout, Seconds: Float): FloatArray {
        val Target: FloatArray = floatArrayOf(Grid.Left.toFloat(), Grid.Top.toFloat(), Grid.Right.toFloat(), Grid.Bottom.toFloat());
        val Current: FloatArray = Panel ?: Target.copyOf();
        for (Index: Int in Current.indices) Current[Index] = AnimationUtil.Approach(Current[Index], Target[Index], PANEL_RATE, Seconds);
        Panel = Current;
        return Current;
    }

    private fun DrawCell(Graphics: GuiGraphicsExtractor, Text: Font, Type: Kind, Stack: ItemStack, Slot: Int, X: Int, Y: Int, Size: Int, Answer: Terminals.Click?, Place: Int, MelodyReady: Boolean, Over: Boolean, Seconds: Float) {
        val Answered: Boolean = Answer != null || MelodyReady;
        val Fill: Int = when {
            Answered -> Solid(CurrentColor.Value);
            Type == Kind.NUMBERS && Place == 1 -> Solid(NextColor.Value);
            Type == Kind.NUMBERS && Place == 2 -> Solid(ThirdColor.Value);
            Type == Kind.NUMBERS && Place > 2 -> ThemeUtil.SURFACE;
            Type == Kind.SAME_COLOR || Type == Kind.MELODY -> ThemeUtil.SURFACE;
            else -> RenderUtil.WithAlpha(ThemeUtil.SURFACE, EMPTY_OPACITY);
        };
        val Hover: Float = AnimationUtil.Approach(Hovers[Slot] ?: 0.0f, if (Over) 1.0f else 0.0f, HOVER_RATE, Seconds);
        Hovers[Slot] = Hover;
        val Pressed: Float = Presses[Slot]?.takeIf {
            Animations.Value;
        }?.let {
            At: Long -> 1.0f - (AnimationUtil.SecondsSince(At) / PRESS_SECONDS).coerceIn(0.0f, 1.0f);
        } ?: 0.0f;
        val Inset: Int = (Pressed * RenderUtil.ScalePixels(PRESS_INSET)).toInt();
        val Border: Int = ARGB.srgbLerp(Hover * HOVER_EDGE, if (Fill ushr 24 == 0xFF) Fill else ThemeUtil.BORDER, ThemeUtil.FOREGROUND);
        RenderUtil.RoundedBox(Graphics, X + Inset, Y + Inset, X + Size - Inset, Y + Size - Inset, RenderUtil.ScalePixels(CELL_RADIUS), Border, Fill);
        val CenterX: Int = X + Size / 2;
        val CenterY: Int = Y + Size / 2;
        when (Type) {
            Kind.NUMBERS -> if (Place >= 0) Label(Graphics, Text, Stack.count.toString(), CenterX, CenterY);
            Kind.SAME_COLOR -> if (Answer != null) Label(Graphics, Text, (if (Answer.Button == Terminals.LEFT_BUTTON) "" else "-") + Answer.Clicks, CenterX, CenterY) else if (!HideItems.Value) Item(Graphics, Stack, CenterX, CenterY);
            Kind.PANES -> {
            };
            else -> if (Type == Kind.MELODY || Answered && !HideItems.Value) Item(Graphics, Stack, CenterX, CenterY);
        };
    }

    private fun Solid(Color: Int): Int {
        return OPAQUE or (Color and RGB);
    }

    private fun Label(Graphics: GuiGraphicsExtractor, Text: Font, Value: String, CenterX: Int, CenterY: Int) {
        RenderUtil.CenteredText(Graphics, Text, Value, CenterX.toFloat(), CenterY.toFloat(), ThemeUtil.FOREGROUND, RenderUtil.TextScale() * NUMBER_GROWTH);
    }

    private fun Item(Graphics: GuiGraphicsExtractor, Stack: ItemStack, CenterX: Int, CenterY: Int) {
        val Pixels: Int = RenderUtil.ScalePixels(ITEM_PIXELS);
        val Scale: Float = Pixels.toFloat() / ITEM_SIZE;
        Graphics.pose().pushMatrix();
        Graphics.pose().translate((CenterX - Pixels / 2).toFloat(), (CenterY - Pixels / 2).toFloat());
        Graphics.pose().scale(Scale, Scale);
        Graphics.item(Stack, 0, 0);
        Graphics.pose().popMatrix();
    }

    @JvmStatic
    fun Click(Open: Screen, MouseX: Double, MouseY: Double, Button: Int) {
        if (Open !is AbstractContainerScreen<*>) return;
        val Game: Minecraft = Minecraft.getInstance();
        val Mode: MultiPlayerGameMode = Game.gameMode ?: return;
        val Self: LocalPlayer = Game.player ?: return;
        val Menu: AbstractContainerMenu = Open.menu;
        val Type: Kind = Terminals.KindOf(Open);
        val Grid: Layout = Layout(Open);
        val RealX: Int = RenderUtil.ToRealPixels(MouseX);
        val RealY: Int = RenderUtil.ToRealPixels(MouseY);
        val Slot: Int = Grid.Cells.keys.firstOrNull {
            Each: Int -> Grid.Contains(Each, RealX, RealY);
        } ?: return;
        val Sent: Map<Int, Int> = Terminals.PREDICTOR.Sent(Menu, PREDICT_MILLIS);
        val Answer: Terminals.Click? = Terminals.Answers(Menu, Type, Terminals.TitleOf(Open), Sent).firstOrNull {
            Each: Terminals.Click -> Each.Slot == Slot;
        };
        if (Answer == null && Type != Kind.MELODY && BlockWrong.Value) return;
        Clicked(Menu, Type, Slot, Answer != null);
        Terminals.Send(Mode, Self, Menu, Type, Slot, Answer?.Button ?: Terminals.ContainerButton(Button));
    }

    fun Clicked(Menu: AbstractContainerMenu, Type: Kind, Slot: Int, Right: Boolean) {
        if (Right) Terminals.PREDICTOR.Clicked(Menu, Slot);
        if (Right) Terminals.ItemClicked(Menu, Slot);
        if (Right && Type == Kind.NUMBERS) Terminals.NumberClicked(Menu, Slot);
        Presses[Slot] = System.nanoTime();
    }

    private fun Follow(Menu: AbstractContainerMenu) {
        if (ShownMenu.get() === Menu) return;
        ShownMenu = WeakReference(Menu);
        OpenedAt = System.nanoTime();
        Panel = null;
        Packed.clear();
        Hovers.clear();
        Presses.clear();
    }

    private fun Layout(Open: AbstractContainerScreen<*>): Layout {
        val Game: Minecraft = Minecraft.getInstance();
        val Menu: AbstractContainerMenu = Open.menu;
        Follow(Menu);
        val Type: Kind = Terminals.KindOf(Open);
        val Cells: MutableMap<Int, IntArray> = linkedMapOf();
        if (Type == Kind.LETTER || Type == Kind.COLOR) {
            for (Slot: Int in Terminals.Targets(Menu, Type, Terminals.TitleOf(Open))) {
                if (Slot !in Packed) Packed[Slot] = intArrayOf(Packed.size % PER_LINE, Packed.size / PER_LINE);
            }
            Cells.putAll(Packed);
        } else {
            val Shown: List<Int> = (0 until Terminals.ContainerSize(Menu)).filter {
                Slot: Int -> Shown(Menu.getSlot(Slot).item);
            };
            val FirstColumn: Int = Shown.minOfOrNull {
                Slot: Int -> Slot % Terminals.ROW;
            } ?: 0;
            val FirstRow: Int = Shown.minOfOrNull {
                Slot: Int -> Slot / Terminals.ROW;
            } ?: 0;
            Shown.forEach {
                Slot: Int -> Cells[Slot] = intArrayOf(Slot % Terminals.ROW - FirstColumn, Slot / Terminals.ROW - FirstRow);
            };
        }
        val Cell: Int = RenderUtil.ScalePixels(CELL);
        val Pitch: Int = Cell + RenderUtil.ScalePixels(GAP);
        val Padding: Int = RenderUtil.ScalePixels(PADDING);
        val TitleHeight: Int = RenderUtil.TextHeight(RenderUtil.TextScale()) + RenderUtil.ScalePixels(TITLE_GAP);
        val Columns: Int = (Cells.values.maxOfOrNull {
            Each: IntArray -> Each[0];
        } ?: 0) + 1;
        val Rows: Int = (Cells.values.maxOfOrNull {
            Each: IntArray -> Each[1];
        } ?: 0) + 1;
        val GridWidth: Int = Columns * Pitch - (Pitch - Cell);
        val GridHeight: Int = Rows * Pitch - (Pitch - Cell);
        val PanelWidth: Int = maxOf(GridWidth, RenderUtil.TextWidth(Terminals.TitleOf(Open), RenderUtil.TextScale())) + 2 * Padding;
        val PanelHeight: Int = TitleHeight + GridHeight + 2 * Padding;
        val Left: Int = (Game.window.width - PanelWidth) / 2;
        val Top: Int = (Game.window.height - PanelHeight) / 2;
        return Layout(Left, Top, Left + PanelWidth, Top + PanelHeight, Left + (PanelWidth - GridWidth) / 2, Top + Padding + TitleHeight, Cell, Pitch, Cells);
    }

    private fun Shown(Stack: ItemStack): Boolean {
        return !Stack.isEmpty && Terminals.Path(Stack) != Terminals.BORDER_PANE;
    }
}
