package dev.sirplancake.client.hud;

import com.mojang.blaze3d.platform.Window;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import kotlin.math.roundToInt;

abstract class HotbarPart(override val ID: String, override val Label: String) : HUDElement {
    companion object {
        const val GAP: Int = 2;
        private const val HOME_X: Double = 0.5;
        private const val HOME_Y: Double = 0.0;
        private const val PERCENT: Float = 100.0f;
        private const val OPACITY: Float = 0.9f;
        private const val TEXT_SCALE: Float = 0.7f;
        private const val SHARP_SCALE: Float = 2.0f;
    }

    override var X: Double = HOME_X;
    override var Y: Double = HOME_Y;
    override var Size: Int = 100;

    protected abstract fun HomeLeft(): Int;

    protected abstract fun HomeTop(): Int;

    protected fun Attached(): Boolean {
        return X == HOME_X && Y == HOME_Y;
    }

    protected fun Attach() {
        X = HOME_X;
        Y = HOME_Y;
    }

    override fun Left(): Int {
        val Screen: Int = Minecraft.getInstance().window.width;
        val Width: Int = Bounds()[0];
        val Start: Int = if (Attached()) HomeLeft() else (X * Screen).roundToInt() - Width / 2;
        return Start.coerceIn(0, maxOf(0, Screen - Width));
    }

    override fun Top(): Int {
        val Screen: Int = Minecraft.getInstance().window.height;
        val Height: Int = Bounds()[1];
        val Start: Int = if (Attached()) HomeTop() else (Y * Screen).roundToInt() - Height;
        return Start.coerceIn(0, maxOf(0, Screen - Height));
    }

    override fun Move(Left: Int, Top: Int) {
        val Screen: Window = Minecraft.getInstance().window;
        val Bounds: IntArray = Bounds();
        X = (Left.coerceIn(0, maxOf(0, Screen.width - Bounds[0])) + Bounds[0] / 2).toDouble() / Screen.width;
        Y = (Top.coerceIn(0, maxOf(0, Screen.height - Bounds[1])) + Bounds[1]).toDouble() / Screen.height;
    }

    override fun Drag(Left: Int, Top: Int) {
        val Screen: Window = Minecraft.getInstance().window;
        val Bounds: IntArray = Bounds();
        val Others: List<HUDElement> = HUDManager.Editable().filter {
            Other: HUDElement -> Other is HotbarPart && Other !== this && Other.Group() !== this;
        };
        val Across: List<IntRange> = Others.map {
            Other: HUDElement -> Other.Left()..Other.Left() + Other.Bounds()[0];
        };
        val Down: List<IntRange> = Others.map {
            Other: HUDElement -> Other.Top()..Other.Top() + Other.Bounds()[1];
        };
        Move(EditGrid.SnapBeside(Left, Bounds[0], Across, Scaled(GAP), Screen.width), EditGrid.SnapBeside(Top, Bounds[1], Down, Scaled(GAP), Screen.height));
    }

    protected fun DrawBox(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Radius: Int) {
        RenderUtil.RoundedBox(Graphics, Left, Top, Right, Top + Bounds()[1], Scaled(Radius), RenderUtil.WithAlpha(ThemeUtil.BORDER, OPACITY), RenderUtil.WithAlpha(ThemeUtil.CARD, OPACITY));
    }

    protected fun InMenu(): Boolean {
        return Minecraft.getInstance().gui.screen() is AbstractContainerScreen<*>;
    }

    protected fun TextScale(): Float {
        val Scale: Float = Pixels(1) * Size / PERCENT * TEXT_SCALE;
        return if (Scale < SHARP_SCALE) Scale else Scale.roundToInt().toFloat();
    }

    protected fun Pixels(Value: Int): Int {
        return Value * Minecraft.getInstance().window.guiScale;
    }

    protected fun Scaled(Value: Int, Size: Int = this.Size): Int {
        return (Pixels(Value) * Size / PERCENT).roundToInt();
    }
}
