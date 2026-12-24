package dev.sirplancake.client.screen;

import dev.sirplancake.client.screen.widget.IconButtonWidget;
import dev.sirplancake.client.screen.widget.Transition;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

class SearchRow(val Name: String, private val Title: String, private val Icon: ItemStack, private val Removable: Boolean) {
    companion object {
        private const val PADDING: Int = 12;
        private const val ITEM_SIZE: Int = 28;
        private const val ICON_SIZE: Int = 18;
        private const val RADIUS: Int = 10;
        private const val SEARCH_ICON: String = "search";
    }

    var Bounds: Box = Box(0, 0, 0, 0);
    private val Hover: Transition = Transition();
    private val Remove: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.CLOSE);

    fun OverRemove(PointX: Double, PointY: Double): Boolean {
        return Removable && Remove.IsOver(RenderUtil.ToRealPixels(PointX), RenderUtil.ToRealPixels(PointY));
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Selected: Boolean, Opacity: Float) {
        val Progress: Float = Hover.Toward(Selected || Bounds.Contains(MouseX.toDouble(), MouseY.toDouble()));
        Bounds.DrawSection(Graphics, Opacity, ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Progress, ThemeUtil.CARD, ThemeUtil.HOVER_SURFACE), RADIUS);
        val Left: Int = RenderUtil.ToRealPixels(Bounds.Left.toDouble()) + RenderUtil.ScalePixels(PADDING);
        val Right: Int = RenderUtil.ToRealPixels(Bounds.Right.toDouble()) - RenderUtil.ScalePixels(PADDING);
        val CenterY: Int = RenderUtil.ToRealPixels(Bounds.Top + Bounds.Height / 2.0);
        val Size: Int = RenderUtil.ScalePixels(ITEM_SIZE);
        val Button: Int = RenderUtil.ScalePixels(IconButtonWidget.SIZE);
        val Scale: Float = RenderUtil.TextScale();
        RenderUtil.BeginHighResolution(Graphics);
        if (Icon.isEmpty) RenderUtil.Icon(Graphics, SEARCH_ICON, Left, CenterY - Size / 2, Size, Size, ICON_SIZE, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opacity)) else RenderUtil.Item(Graphics, Icon, Left, CenterY - Size / 2, Size, Opacity);
        RenderUtil.Text(Graphics, Title, Left + Size + RenderUtil.ScalePixels(PADDING), CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale);
        if (Removable) {
            Remove.Opacity = Opacity;
            Remove.SetBounds(Right - Button, CenterY - Button / 2, Button, Button);
            Remove.Render(Graphics, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        }
        RenderUtil.EndHighResolution(Graphics);
    }
}