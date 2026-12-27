package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.Textures;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

class ModuleWidget(private val Module: Module, private val HasSettings: Boolean, private val OnOpen: () -> Unit) : BaseWidget() {
    companion object {
        const val HEIGHT: Int = 153;
        const val PADDING: Int = 10;
        const val TITLE_HEIGHT: Int = 20;
        private const val BUTTON_HEIGHT: Int = 36;
        private const val GAP: Int = 7;
        private const val PICTURE_SIZE: Int = 85;
    }

    private val Picture: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/module/" + Module.ID + ".png");
    private val Gear: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.GEAR, true);
    private val Toggle: ToggleWidget = ToggleWidget(Module);
    private val Lit: Transition = Transition(Module.Enabled);

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Padding: Int = RenderUtil.ScalePixels(PADDING);
        val ButtonHeight: Int = RenderUtil.ScalePixels(BUTTON_HEIGHT);
        val Left: Int = X + Padding;
        val Top: Int = Y + Height - Padding - ButtonHeight;
        val ToggleLeft: Int = if (HasSettings) Left + ButtonHeight + RenderUtil.ScalePixels(GAP) else Left;
        Gear.SetBounds(Left, Top, ButtonHeight, ButtonHeight);
        Toggle.SetBounds(ToggleLeft, Top, X + Width - Padding - ToggleLeft, ButtonHeight);
        Gear.Opacity = Opacity;
        Gear.Fill = Fill;
        Toggle.Opacity = Opacity;
        DrawPicture(Graphics, (Y + Padding + RenderUtil.ScalePixels(TITLE_HEIGHT) + Top) / 2);
        if (HasSettings) Gear.Render(Graphics, MouseX, MouseY);
        Toggle.Render(Graphics, MouseX, MouseY);
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (HasSettings && Gear.MouseClicked(MouseX, MouseY)) {
            OnOpen();
            return false;
        }
        return Toggle.MouseClicked(MouseX, MouseY);
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return Toggle.Cursor(MouseX, MouseY) ?: if (HasSettings) Gear.Cursor(MouseX, MouseY) else null;
    }

    private fun DrawPicture(Graphics: GuiGraphicsExtractor, CenterY: Int) {
        val Size: Int = RenderUtil.ScalePixels(PICTURE_SIZE);
        val Color: Int = ARGB.srgbLerp(Lit.Toward(Module.Enabled), ThemeUtil.ACCENT, ThemeUtil.FOREGROUND);
        Textures.Draw(Graphics, Picture, X + (Width - Size) / 2, CenterY - Size / 2, 0.0f, 0.0f, Size, Size, Size, Size, Fade(Color));
    }
}
