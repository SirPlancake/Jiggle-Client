package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.hud.HUDElement;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.JiggleScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import kotlin.math.roundToInt;

class GUIEditScreen : JiggleScreen(Component.literal("Edit GUI")) {
    companion object {
        private const val GRID_SIZE: Int = 16;
        private const val GRID_OPACITY: Float = 0.05f;
        private const val GRID_DRAG_OPACITY: Float = 0.1f;
        private const val SIZE_STEP: Int = 5;
        private const val MIN_SIZE: Int = 25;
        private const val MAX_SIZE: Int = 400;
        private const val HANDLE_SIZE: Int = 14;
    }

    private var Dragging: HUDElement? = null;
    private var Resizing: Boolean = false;
    private var OffsetX: Int = 0;
    private var OffsetY: Int = 0;

    override fun DrawBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
    }

    override fun DrawForeground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Hovered: HUDElement? = Dragging ?: ElementAt(MouseX.toDouble(), MouseY.toDouble());
        RenderUtil.BeginHighResolution(Graphics);
        DrawGrid(Graphics);
        for (Element: HUDElement in HUDManager.Editable()) DrawElement(Graphics, Element, Element === Hovered);
        RenderUtil.EndHighResolution(Graphics);
        if (Hovered != null) Graphics.requestCursor(CursorTypes.RESIZE_ALL);
    }

    override fun mouseClicked(Event: MouseButtonEvent, DoubleClick: Boolean): Boolean {
        val Element: HUDElement? = ElementAt(Event.x(), Event.y());
        if (Event.button() != InputConstants.MOUSE_BUTTON_LEFT || Element == null) return super.mouseClicked(Event, DoubleClick);
        Dragging = Element;
        OffsetX = RenderUtil.ToRealPixels(Event.x()) - Element.Left();
        OffsetY = RenderUtil.ToRealPixels(Event.y()) - Element.Top();
        Resizing = OnHandle(Element);
        if (Resizing) OffsetX -= Element.Bounds()[0];
        return true;
    }

    override fun mouseDragged(Event: MouseButtonEvent, DeltaX: Double, DeltaY: Double): Boolean {
        val Element: HUDElement = Dragging ?: return super.mouseDragged(Event, DeltaX, DeltaY);
        if (Resizing) {
            Resize(Element, RenderUtil.ToRealPixels(Event.x()) - OffsetX, RenderUtil.ToRealPixels(Event.y()) - OffsetY);
            return true;
        }
        val Free: Boolean = Event.hasShiftDown();
        Element.Move(Snap(RenderUtil.ToRealPixels(Event.x()) - OffsetX, Free), Snap(RenderUtil.ToRealPixels(Event.y()) - OffsetY, Free));
        return true;
    }

    override fun mouseReleased(Event: MouseButtonEvent): Boolean {
        Dragging = null;
        Resizing = false;
        return super.mouseReleased(Event);
    }

    override fun mouseScrolled(MouseX: Double, MouseY: Double, Horizontal: Double, Vertical: Double): Boolean {
        val Element: HUDElement? = ElementAt(MouseX, MouseY);
        if (Vertical == 0.0 || Element == null) return super.mouseScrolled(MouseX, MouseY, Horizontal, Vertical);
        Element.Size = (Element.Size + if (Vertical > 0) SIZE_STEP else -SIZE_STEP).coerceIn(MIN_SIZE, MAX_SIZE);
        return true;
    }

    private fun OnHandle(Element: HUDElement): Boolean {
        val Handle: Int = RenderUtil.ScalePixels(HANDLE_SIZE);
        return Element.Resizable && OffsetX >= Element.Bounds()[0] - Handle && OffsetY < Handle;
    }

    private fun Resize(Element: HUDElement, Right: Int, Top: Int) {
        val Bottom: Int = Element.Top() + Element.Bounds()[1];
        val Left: Int = Element.Left();
        Element.Resize(minOf(Right, minecraft.window.width) - Left, Bottom - maxOf(Top, 0));
        Element.Move(Left, Bottom - Element.Bounds()[1]);
    }

    private fun ElementAt(MouseX: Double, MouseY: Double): HUDElement? {
        return HUDManager.ElementAt(RenderUtil.ToRealPixels(MouseX), RenderUtil.ToRealPixels(MouseY));
    }

    private fun Snap(Position: Int, Free: Boolean): Int {
        if (Free) return Position;
        val Step: Int = RenderUtil.ScalePixels(GRID_SIZE);
        return (Position.toFloat() / Step).roundToInt() * Step;
    }

    private fun DrawGrid(Graphics: GuiGraphicsExtractor) {
        val Width: Int = minecraft.window.width;
        val Height: Int = minecraft.window.height;
        val Step: Int = RenderUtil.ScalePixels(GRID_SIZE);
        val Color: Int = RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, if (Dragging != null) GRID_DRAG_OPACITY else GRID_OPACITY);
        for (X: Int in Step until Width step Step) Graphics.fill(X, 0, X + 1, Height, Color);
        for (Y: Int in Step until Height step Step) Graphics.fill(0, Y, Width, Y + 1, Color);
    }

    private fun DrawElement(Graphics: GuiGraphicsExtractor, Element: HUDElement, Hovered: Boolean) {
        val Left: Int = Element.Left();
        val Top: Int = Element.Top();
        val Bounds: IntArray = Element.Bounds();
        if (Element.Visible()) Element.Draw(Graphics, Left, Top) else Element.Preview(Graphics, Left, Top);
        if (!Hovered) return;
        DrawOutline(Graphics, Left, Top, Left + Bounds[0], Top + Bounds[1]);
        if (Element.Resizable) DrawHandle(Graphics, Left + Bounds[0], Top);
    }

    private fun DrawHandle(Graphics: GuiGraphicsExtractor, Right: Int, Top: Int) {
        val Handle: Int = RenderUtil.ScalePixels(HANDLE_SIZE);
        RenderUtil.RoundedFill(Graphics, Right - Handle, Top, Right, Top + Handle, Handle / 4, ThemeUtil.RING);
    }

    private fun DrawOutline(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Bottom: Int) {
        val Thickness: Int = RenderUtil.ScalePixels(1);
        Graphics.fill(Left - Thickness, Top - Thickness, Right + Thickness, Top, ThemeUtil.RING);
        Graphics.fill(Left - Thickness, Bottom, Right + Thickness, Bottom + Thickness, ThemeUtil.RING);
        Graphics.fill(Left - Thickness, Top, Left, Bottom, ThemeUtil.RING);
        Graphics.fill(Right, Top, Right + Thickness, Bottom, ThemeUtil.RING);
    }
}
