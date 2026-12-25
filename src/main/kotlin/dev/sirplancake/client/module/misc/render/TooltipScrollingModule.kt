package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.mixin.ClientTextTooltipAccessor;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.version.Slots;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Style;
import org.joml.Matrix3x2fStack;

object TooltipScrollingModule : Module {
    private class Shown(var Scrolled: Int, var SeenAt: Long);

    private const val FOLD: String = "Fold";
    private const val MOVE: String = "Move";
    private const val BOTTOM: String = "Bottom";
    private const val TOP: String = "Top";
    private const val CONTROL: String = "Ctrl";
    private const val SHIFT: String = "Shift";
    private const val ALT: String = "Alt";
    private const val NO_KEY: String = "None";
    private const val LEAST_LINES: Int = 1;
    private const val MOST_LINES: Int = 10;
    private const val LINE_HEIGHT: Int = 10;
    private const val GONE_MILLIS: Long = 250L;

    override val ID: String = "tooltip_scrolling";
    override val Name: String = "Tooltip Scrolling";
    override val Description: String = "Hold Shift and scroll up to fold an item's lore line by line. Scroll down to bring it back.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.1.0";
    override var Enabled: Boolean = false;
    private val Mode: StringSetting = StringSetting("style", FOLD);
    private val FoldFrom: StringSetting = StringSetting("fold_from", BOTTOM);
    private val HeldKey: StringSetting = StringSetting("held_key", SHIFT);
    private val Speed: IntSetting = IntSetting("lines", LEAST_LINES, LEAST_LINES..MOST_LINES);
    private val Reverse: BooleanSetting = BooleanSetting("reverse", false);
    override val Stored: List<Setting<*>> = listOf(Mode, FoldFrom, HeldKey, Speed, Reverse);

    private val Visible: MutableMap<Pair<String, Int?>, Shown> = mutableMapOf();
    private var Rest: Double = 0.0;
    private var Offset: Int = 0;

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Options" to listOf(
            SettingRows.Choice("Style", Mode, listOf(FOLD, MOVE)),
            SettingRows.Choice("Fold From", FoldFrom, listOf(BOTTOM, TOP)),
            SettingRows.Choice("Key To Hold", HeldKey, listOf(SHIFT, CONTROL, ALT, NO_KEY)),
            SettingRows.Slider("Lines Per Scroll", Speed, LEAST_LINES, MOST_LINES),
            SettingRows.Toggle("Reverse Direction", Reverse)
        ));
    }

    @JvmStatic
    fun Scroll(Up: Double): Boolean {
        Forget();
        if (!Enabled || Visible.isEmpty() || !IsKeyHeld()) return false;
        Rest += Up;
        val Steps: Int = Rest.toInt();
        Rest -= Steps;
        Visible.values.forEach {
            Tooltip: Shown -> Tooltip.Scrolled += Steps * Speed.Value * if (Reverse.Value) -1 else 1;
        };
        return true;
    }

    @JvmStatic
    fun Fold(Lines: List<ClientTooltipComponent>): List<ClientTooltipComponent> {
        Offset = 0;
        if (!Enabled || Lines.size < 2 || !HypixelUtil.IsHypixel()) return Lines;
        val Tooltip: Shown = Follow(Lines.first());
        val Lore: Int = Lines.size - 1;
        Tooltip.Scrolled = Tooltip.Scrolled.coerceIn(if (Mode.Value == MOVE) -Lore else 0, Lore);
        if (Mode.Value == MOVE) {
            Offset = Tooltip.Scrolled * LINE_HEIGHT;
            return Lines;
        }
        return if (FoldFrom.Value == TOP) Lines.take(1) + Lines.drop(1 + Tooltip.Scrolled) else Lines.dropLast(Tooltip.Scrolled);
    }

    @JvmStatic
    fun Move(Pose: Matrix3x2fStack) {
        if (Offset != 0) Pose.translate(0.0f, Offset.toFloat());
    }

    private fun Follow(Title: ClientTooltipComponent): Shown {
        Forget();
        val Open: Screen? = Minecraft.getInstance().gui.screen();
        val Slot: Int? = if (Open is AbstractContainerScreen<*>) Slots.Hovered(Open)?.index else null;
        val Now: Long = System.currentTimeMillis();
        val Tooltip: Shown = Visible.getOrPut(Pair(TextOf(Title), Slot)) {
            Shown(0, Now);
        };
        Tooltip.SeenAt = Now;
        return Tooltip;
    }

    private fun Forget() {
        val Now: Long = System.currentTimeMillis();
        Visible.values.removeAll {
            Tooltip: Shown -> Now - Tooltip.SeenAt > GONE_MILLIS;
        };
    }

    private fun TextOf(Line: ClientTooltipComponent): String {
        val Text: StringBuilder = StringBuilder();
        (Line as? ClientTextTooltipAccessor)?.Text()?.accept {
            _: Int, _: Style, Letter: Int ->
            Text.appendCodePoint(Letter);
            true;
        };
        return Text.toString();
    }

    private fun IsKeyHeld(): Boolean {
        val Game: Minecraft = Minecraft.getInstance();
        return when (HeldKey.Value) {
            CONTROL -> Game.hasControlDown();
            ALT -> Game.hasAltDown();
            NO_KEY -> true;
            else -> Game.hasShiftDown();
        };
    }
}