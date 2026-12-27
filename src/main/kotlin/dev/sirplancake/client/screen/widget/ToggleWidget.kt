package dev.sirplancake.client.screen.widget;

import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;

class ToggleWidget(private val Module: Module) : BaseWidget() {
    companion object {
        private const val RADIUS: Int = 6;
        private const val ENABLED_TEXT: String = "Enabled";
        private const val DISABLED_TEXT: String = "Disabled";
    }

    private val Lit: Transition = Transition(Module.Enabled);
    private val Hover: Transition = Transition();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Progress: Float = Lit.Toward(Module.Enabled);
        val Over: Float = Hover.Toward(IsOver(MouseX, MouseY));
        val Border: Int = ARGB.srgbLerp(Progress, ThemeUtil.BORDER, ThemeUtil.ACCENT);
        val Fill: Int = ARGB.srgbLerp(Progress, ARGB.srgbLerp(Over, ThemeUtil.SURFACE, ThemeUtil.HOVER_SURFACE), ARGB.srgbLerp(Over, ThemeUtil.ACCENT, ThemeUtil.ACCENT_HOVER));
        val Color: Int = ARGB.srgbLerp(maxOf(Progress, Over), ThemeUtil.MUTED_FOREGROUND, ThemeUtil.FOREGROUND);
        RenderUtil.RoundedBox(Graphics, X, Y, X + Width, Y + Height, RenderUtil.ScalePixels(RADIUS), Fade(Border), Fade(Fill));
        RenderUtil.CenteredText(Graphics, Minecraft.getInstance().font, if (Module.Enabled) ENABLED_TEXT else DISABLED_TEXT, X + Width / 2.0f, Y + Height / 2.0f, Fade(Color));
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!IsOver(MouseX, MouseY)) return false;
        Module.Enabled = !Module.Enabled;
        return true;
    }
}
