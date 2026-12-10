package dev.sirplancake.client.screen.widget;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class ConfirmWidget(Label: String, private val Title: String, private val Message: String, private val OnConfirm: () -> Unit) : BaseWidget() {
    companion object {
        private const val MINIMUM_WIDTH: Int = 380;
        private const val DIALOG_HEIGHT: Int = 148;
        private const val PADDING: Int = 20;
        private const val LINE_GAP: Int = 14;
        private const val BUTTON_GAP: Int = 8;
        private const val RADIUS: Int = 10;
    }

    private val Trigger: ButtonWidget = ButtonWidget(Label, false) {
        Open = true;
        Appear = Transition();
    };
    private val Cancel: ButtonWidget = ButtonWidget("Cancel", false, "x") {
        Open = false;
    };
    private val Accept: ButtonWidget = ButtonWidget("Yes", true, "check") {
        Open = false;
        OnConfirm();
    };
    private var Open: Boolean = false;
    private var Appear: Transition = Transition();

    fun FittingWidth(): Int {
        return Trigger.FittingWidth();
    }

    override fun Render(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Trigger.SetBounds(X, Y, Width, Height);
        Trigger.Opacity = Opacity;
        Trigger.Render(Graphics, MouseX, MouseY);
    }

    override fun RenderOverlay(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (!Open) return;
        val Progress: Float = Appear.Toward(true);
        val Screen: Window = Minecraft.getInstance().window;
        val Scale: Float = RenderUtil.TextScale();
        val Padding: Int = RenderUtil.ScalePixels(PADDING);
        val Left: Int = DialogLeft();
        val Top: Int = DialogTop();
        val Right: Int = Left + DialogWidth();
        val Bottom: Int = Top + RenderUtil.ScalePixels(DIALOG_HEIGHT);
        Graphics.fill(0, 0, Screen.width, Screen.height, RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Progress));
        RenderUtil.RoundedBox(Graphics, Left, Top, Right, Bottom, RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(ThemeUtil.BORDER, Progress), RenderUtil.WithAlpha(ThemeUtil.CARD, Progress));
        RenderUtil.Text(Graphics, Title, Left + Padding, Top + Padding, RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, Progress), Scale);
        RenderUtil.Text(Graphics, Message, Left + Padding, Top + Padding + RenderUtil.TextHeight(Scale) + RenderUtil.ScalePixels(LINE_GAP), RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Progress), Scale);
        val ButtonHeight: Int = RenderUtil.ScalePixels(ButtonWidget.HEIGHT);
        val ButtonTop: Int = Bottom - Padding - ButtonHeight;
        Accept.SetBounds(Right - Padding - Accept.FittingWidth(), ButtonTop, Accept.FittingWidth(), ButtonHeight);
        Cancel.SetBounds(Accept.X - RenderUtil.ScalePixels(BUTTON_GAP) - Cancel.FittingWidth(), ButtonTop, Cancel.FittingWidth(), ButtonHeight);
        listOf(Cancel, Accept).forEach {
            Button: ButtonWidget ->
            Button.Opacity = Progress;
            Button.Render(Graphics, MouseX, MouseY);
        };
    }

    override fun MouseClicked(MouseX: Int, MouseY: Int): Boolean {
        if (!Open) return Trigger.MouseClicked(MouseX, MouseY);
        if (!Cancel.MouseClicked(MouseX, MouseY) && !Accept.MouseClicked(MouseX, MouseY) && !InDialog(MouseX, MouseY)) Open = false;
        return true;
    }

    override fun HasOverlay(): Boolean {
        return Open;
    }

    override fun IsModal(): Boolean {
        return true;
    }

    override fun Blur() {
        Open = false;
        Focused = false;
    }

    override fun Cursor(MouseX: Int, MouseY: Int): CursorType? {
        if (!Open) return super.Cursor(MouseX, MouseY);
        return if (Cancel.IsOver(MouseX, MouseY) || Accept.IsOver(MouseX, MouseY)) CursorTypes.POINTING_HAND else null;
    }

    private fun InDialog(MouseX: Int, MouseY: Int): Boolean {
        return MouseX >= DialogLeft() && MouseX < DialogLeft() + DialogWidth() && MouseY >= DialogTop() && MouseY < DialogTop() + RenderUtil.ScalePixels(DIALOG_HEIGHT);
    }

    private fun DialogLeft(): Int {
        return (Minecraft.getInstance().window.width - DialogWidth()) / 2;
    }

    private fun DialogWidth(): Int {
        val Scale: Float = RenderUtil.TextScale();
        val Widest: Int = maxOf(RenderUtil.TextWidth(Title, Scale), RenderUtil.TextWidth(Message, Scale));
        return maxOf(RenderUtil.ScalePixels(MINIMUM_WIDTH), Widest + RenderUtil.ScalePixels(PADDING) * 2);
    }

    private fun DialogTop(): Int {
        return (Minecraft.getInstance().window.height - RenderUtil.ScalePixels(DIALOG_HEIGHT)) / 2;
    }
}
