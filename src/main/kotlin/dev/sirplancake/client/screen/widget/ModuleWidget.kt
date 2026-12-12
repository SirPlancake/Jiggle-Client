package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.sirplancake.client.util.RenderUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class ModuleWidget(Enabled: Boolean, OnToggle: (Boolean) -> Unit = {
    _: Boolean ->
}, private val OnOpen: () -> Unit) : BaseWidget() {
    companion object {
        private const val GAP: Int = 12;
        const val WIDTH: Int = IconButtonWidget.SIZE + GAP + SwitchWidget.WIDTH;
        const val HEIGHT: Int = IconButtonWidget.SIZE;
    }

    private val Gear: IconButtonWidget = IconButtonWidget(IconButtonWidget.Icon.GEAR);
    private val Switch: SwitchWidget = SwitchWidget(Enabled, OnToggle);

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val GearSize: Int = RenderUtil.ScalePixels(IconButtonWidget.SIZE);
        val SwitchWidth: Int = RenderUtil.ScalePixels(SwitchWidget.WIDTH);
        val SwitchHeight: Int = RenderUtil.ScalePixels(SwitchWidget.HEIGHT);
        val CenterY: Int = Y + Height / 2;
        Switch.SetBounds(X + Width - SwitchWidth, CenterY - SwitchHeight / 2, SwitchWidth, SwitchHeight);
        Gear.SetBounds(Switch.X - RenderUtil.ScalePixels(GAP) - GearSize, CenterY - GearSize / 2, GearSize, GearSize);
        Gear.Opacity = Opacity;
        Switch.Opacity = Opacity;
        Gear.Render(Graphics, MouseX, MouseY);
        Switch.Render(Graphics, MouseX, MouseY);
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (Gear.MouseClicked(MouseX, MouseY)) {
            OnOpen();
            return false;
        }
        return Switch.MouseClicked(MouseX, MouseY);
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        return Switch.Cursor(MouseX, MouseY) ?: Gear.Cursor(MouseX, MouseY);
    }
}
