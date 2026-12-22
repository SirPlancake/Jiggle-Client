package dev.sirplancake.client.screen.profile;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.profile.SkyBlockProfile;
import dev.sirplancake.client.screen.Box;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

class ItemTab(val Name: String, private val Icon: () -> ItemStack, val Page: (ProfilePainter, SkyBlockProfile) -> Int) {
    companion object {
        private const val ICON_SIZE: Int = 28;
        private const val RADIUS: Int = 8;
        private const val HOVERED: Float = 0.5f;
    }

    private val Hover: Transition = Transition();
    private val Chosen: Transition = Transition();
    var Bounds: Box = Box(0, 0, 0, 0);

    fun Draw(Graphics: GuiGraphicsExtractor, PointX: Double, PointY: Double, Selected: Boolean, Opacity: Float) {
        val Over: Boolean = Bounds.Contains(PointX, PointY);
        val Progress: Float = maxOf(Hover.Toward(Over) * HOVERED, Chosen.Toward(Selected));
        val Size: Int = RenderUtil.ScalePixels(ICON_SIZE);
        Bounds.DrawSection(Graphics, Opacity, ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.ACCENT), ARGB.srgbLerp(Progress, ThemeUtil.CARD, ThemeUtil.HOVER_SURFACE), RADIUS);
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.Item(Graphics, Icon(), Centered(Bounds.Left, Bounds.Width, Size), Centered(Bounds.Top, Bounds.Height, Size), Size, Opacity);
        RenderUtil.EndHighResolution(Graphics);
        if (Over) Graphics.requestCursor(CursorTypes.POINTING_HAND);
    }

    private fun Centered(Start: Int, Length: Int, Size: Int): Int {
        return RenderUtil.ToRealPixels(Start.toDouble()) + (RenderUtil.ToRealPixels(Length.toDouble()) - Size) / 2;
    }
}
