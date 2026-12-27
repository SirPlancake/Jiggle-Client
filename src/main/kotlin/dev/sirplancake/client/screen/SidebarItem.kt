package dev.sirplancake.client.screen;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.Textures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import kotlin.math.roundToInt;

class SidebarItem(val Name: String, IconName: String, private val Centered: Boolean = false, private val Rest: Float = 0.0f, private val Count: Int? = null) {
    companion object {
        private const val HOVER_RATE: Float = 16.0f;
        private const val ICON_SIZE: Int = 20;
        private const val PADDING: Int = 16;
        private const val ICON_GAP: Int = 12;
        private const val COUNT_GAP: Int = 10;
        private const val COUNT_SHRINK: Float = 0.8f;
    }

    private val Icon: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/" + IconName + ".png");
    var Bounds: Box = Box(0, 0, 0, 0);
    private var Hover: Float = Rest;
    private var LastFrame: Long = System.nanoTime();

    fun Draw(Graphics: GuiGraphicsExtractor, Hovered: Boolean, Selected: Boolean, Opacity: Float) {
        Hover = AnimationUtil.Approach(Hover, if (Hovered || Selected) 1.0f else Rest, HOVER_RATE, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
        Bounds.DrawSection(Graphics, Opacity, ARGB.srgbLerp(Hover, ThemeUtil.BORDER, ThemeUtil.HOVER_BORDER), ARGB.srgbLerp(Hover, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE));
        val Color: Int = RenderUtil.WithAlpha(ARGB.srgbLerp(Hover, ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND), Opacity);
        val TextFont: Font = Minecraft.getInstance().font;
        val Size: Int = RenderUtil.ScalePixels(ICON_SIZE);
        val Gap: Int = RenderUtil.ScalePixels(ICON_GAP);
        val CountScale: Float = RenderUtil.TextScale() * COUNT_SHRINK;
        val CountRoom: Int = if (Count == null) 0 else RenderUtil.TextWidth(Count.toString(), CountScale) + RenderUtil.ScalePixels(COUNT_GAP);
        val FullWidth: Float = (TextFont.width(Name) - 1) * RenderUtil.TextScale();
        val Room: Int = RenderUtil.ToRealPixels(Bounds.Width.toDouble()) - Size - Gap - RenderUtil.ScalePixels(PADDING) * 2 - CountRoom;
        val TextWidth: Float = minOf(FullWidth, Room.toFloat());
        val Inset: Int = if (Centered) (RenderUtil.ToRealPixels(Bounds.Width.toDouble()) - Size - Gap - TextWidth.roundToInt()) / 2 else RenderUtil.ScalePixels(PADDING);
        val IconLeft: Int = RenderUtil.ToRealPixels(Bounds.Left.toDouble()) + Inset;
        val TextLeft: Int = IconLeft + Size + Gap;
        val CenterY: Int = RenderUtil.ToRealPixels(Bounds.Top + Bounds.Height / 2.0);
        RenderUtil.BeginHighResolution(Graphics);
        Textures.Draw(Graphics, Icon, IconLeft, CenterY - Size / 2, 0.0f, 0.0f, Size, Size, Size, Size, Color);
        RenderUtil.CenteredText(Graphics, TextFont, Name, TextLeft + TextWidth / 2.0f, CenterY.toFloat(), Color, RenderUtil.TextScale() * TextWidth / FullWidth);
        if (Count != null) RenderUtil.Text(Graphics, Count.toString(), RenderUtil.ToRealPixels(Bounds.Right.toDouble()) - RenderUtil.ScalePixels(PADDING) - RenderUtil.TextWidth(Count.toString(), CountScale), CenterY - RenderUtil.TextHeight(CountScale) / 2, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opacity), CountScale);
        RenderUtil.EndHighResolution(Graphics);
    }
}
