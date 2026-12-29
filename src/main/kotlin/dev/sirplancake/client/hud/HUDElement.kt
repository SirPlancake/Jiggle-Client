package dev.sirplancake.client.hud;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import kotlin.math.roundToInt;

interface HUDElement {
    companion object {
        private const val SMALLEST: Int = 25;
        private const val LARGEST: Int = 400;
    }

    val ID: String;
    val Label: String;
    var X: Double;
    var Y: Double;
    var Size: Int;
    val Sizes: IntRange
        get() = SMALLEST..LARGEST;
    val Resizable: Boolean
        get() = false;

    fun Editable(): Boolean {
        return true;
    }

    fun Resize(Width: Int, Height: Int) {
    }

    fun Visible(): Boolean;

    fun Bounds(): IntArray;

    fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int);

    fun Preview(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        Draw(Graphics, Left, Top);
    }

    fun Left(): Int {
        val Width: Int = Minecraft.getInstance().window.width;
        return Clamp((X * Width).roundToInt(), Width - Bounds()[0]);
    }

    fun Top(): Int {
        val Height: Int = Minecraft.getInstance().window.height;
        return Clamp((Y * Height).roundToInt(), Height - Bounds()[1]);
    }

    fun Move(Left: Int, Top: Int) {
        val Screen: Window = Minecraft.getInstance().window;
        val Bounds: IntArray = Bounds();
        X = Clamp(Left, Screen.width - Bounds[0]).toDouble() / Screen.width;
        Y = Clamp(Top, Screen.height - Bounds[1]).toDouble() / Screen.height;
    }

    fun Drag(Left: Int, Top: Int) {
        val Screen: Window = Minecraft.getInstance().window;
        val Bounds: IntArray = Bounds();
        Move(EditGrid.SnapStart(Left, Bounds[0], Screen.width), EditGrid.SnapStart(Top, Bounds[1], Screen.height));
    }

    fun Group(): HUDElement {
        return this;
    }

    fun Contains(PointX: Int, PointY: Int): Boolean {
        val Bounds: IntArray = Bounds();
        val Left: Int = Left();
        val Top: Int = Top();
        return PointX >= Left && PointX < Left + Bounds[0] && PointY >= Top && PointY < Top + Bounds[1];
    }

    private fun Clamp(Position: Int, Limit: Int): Int {
        return Position.coerceIn(0, maxOf(0, Limit));
    }
}
