package dev.sirplancake.client.screen;

import dev.sirplancake.client.update.VersionChecker;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

object FeatureLabel {
    private const val UNRELEASED: String = "Next";
    private const val NEW: String = "NEW";
    private const val SHRINK: Float = 1.2f;
    private const val LINE_GAP: Int = 7;
    private const val BADGE_GAP: Int = 8;
    private const val BADGE_PADDING: Int = 5;
    private const val BADGE_HEIGHT: Int = 15;
    private const val RADIUS: Int = 4;
    private const val FILL_OPACITY: Float = 0.24f;

    fun Draw(Graphics: GuiGraphicsExtractor, Name: String, Added: String, Left: Int, CenterY: Int, Scale: Float, Opacity: Float) {
        val Small: Float = RenderUtil.TextScale() / SHRINK;
        val Version: String = if (Added == UNRELEASED) Added else "v" + Added;
        val Lower: Int = RenderUtil.TextHeight(Scale) + RenderUtil.ScalePixels(LINE_GAP);
        val Top: Int = CenterY - (Lower + RenderUtil.TextHeight(Small)) / 2;
        RenderUtil.Text(Graphics, Name, Left, Top, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Opacity), Scale);
        RenderUtil.Text(Graphics, Version, Left, Top + Lower, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opacity), Small);
        if (Added != UNRELEASED && Added != VersionChecker.Installed()) return;
        DrawBadge(Graphics, Left + RenderUtil.TextWidth(Version, Small) + RenderUtil.ScalePixels(BADGE_GAP), Top + Lower + RenderUtil.TextHeight(Small) / 2, Small, Opacity);
    }

    private fun DrawBadge(Graphics: GuiGraphicsExtractor, Left: Int, CenterY: Int, Scale: Float, Opacity: Float) {
        val Padding: Int = RenderUtil.ScalePixels(BADGE_PADDING);
        val Height: Int = RenderUtil.ScalePixels(BADGE_HEIGHT);
        val Top: Int = CenterY - Height / 2;
        RenderUtil.RoundedFill(Graphics, Left, Top, Left + RenderUtil.TextWidth(NEW, Scale) + Padding * 2, Top + Height, RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(ThemeUtil.RING, FILL_OPACITY * Opacity));
        RenderUtil.Text(Graphics, NEW, Left + Padding, CenterY - RenderUtil.TextHeight(Scale) / 2, RenderUtil.WithAlpha(ThemeUtil.RING, Opacity), Scale);
    }
}