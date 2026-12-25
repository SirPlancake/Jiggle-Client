package dev.sirplancake.client.screen.widget;

import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.update.VersionChecker;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class HintIconWidget private constructor(private val File: String, private val Color: Int, val Hint: String) : BaseWidget() {
    companion object {
        private const val UNRELEASED: String = "Next";
        private const val ICON_SIZE: Int = 17;
        private const val GAP: Int = 6;
        private const val RADIUS: Int = 6;
        private const val HOVER_OPACITY: Float = 0.24f;

        fun Danger(): HintIconWidget {
            return HintIconWidget("warning", ThemeUtil.DANGER, "Dangerous feature. Use it at your own risk.");
        }

        fun For(Module: Module): List<HintIconWidget> {
            val IsNew: Boolean = Module.Added == UNRELEASED || Module.Added == VersionChecker.Installed();
            return listOfNotNull(if (Module.Dangerous) Danger() else null, if (IsNew) New() else null);
        }

        fun LeftOf(ControlLeft: Int, Count: Int): Int {
            return ControlLeft - (RenderUtil.ScalePixels(GAP) + Size()) * Count;
        }

        fun RenderAll(Graphics: GuiGraphicsExtractor, Icons: List<HintIconWidget>, ControlLeft: Int, CenterY: Int, MouseX: Int, MouseY: Int, Opacity: Float) {
            Icons.forEachIndexed {
                Index: Int, Icon: HintIconWidget ->
                Icon.SetBounds(LeftOf(ControlLeft, Index + 1), CenterY - Size() / 2, Size(), Size());
                Icon.Opacity = Opacity;
                Icon.Render(Graphics, MouseX, MouseY);
            };
        }

        private fun New(): HintIconWidget {
            return HintIconWidget("sparkles", ThemeUtil.RING, "New in this version.");
        }

        private fun Size(): Int {
            return RenderUtil.ScalePixels(IconButtonWidget.SIZE);
        }
    }

    private val Hover: Transition = Transition();

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Fill: Float = Hover.Toward(IsOver(MouseX, MouseY)) * HOVER_OPACITY;
        RenderUtil.RoundedFill(Graphics, X, Y, X + Width, Y + Height, RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(Color, Fill * Opacity));
        RenderUtil.Icon(Graphics, File, X, Y, Width, Height, ICON_SIZE, Fade(Color));
    }
}