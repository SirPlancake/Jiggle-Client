package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.hud.EditGrid;
import dev.sirplancake.client.hud.HUDElement;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.screen.widget.SegmentedWidget;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.JiggleScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

class GUIEditScreen : JiggleScreen(Component.literal("Edit GUI")) {
    companion object {
        private const val GRID_OPACITY: Float = 0.05f;
        private const val GRID_DRAG_OPACITY: Float = 0.1f;
        private const val SIZE_STEP: Int = 5;
        private const val HANDLE_SIZE: Int = 14;
        private const val BAR_WIDTH: Int = 420;
        private const val BAR_TOP: Int = 16;
    }

    private val GridBar: SegmentedWidget = SegmentedWidget(EditGrid.NAMES, EditGrid.NAMES[EditGrid.Chosen.Value]);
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
        if (Dragging == null) DrawBar(Graphics, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
        RenderUtil.EndHighResolution(Graphics);
        if (Hovered != null) Graphics.requestCursor(CursorTypes.RESIZE_ALL);
    }

    private fun DrawBar(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Width: Int = RenderUtil.ScalePixels(BAR_WIDTH);
        GridBar.SetBounds((minecraft.window.width - Width) / 2, RenderUtil.ScalePixels(BAR_TOP), Width, RenderUtil.ScalePixels(SegmentedWidget.HEIGHT));
        GridBar.Render(Graphics, MouseX, MouseY);
        GridBar.Cursor(MouseX, MouseY)?.let(Graphics::requestCursor);
    }

    override fun mouseClicked(Event: MouseButtonEvent, DoubleClick: Boolean): Boolean {
        if (Event.button() == InputConstants.MOUSE_BUTTON_LEFT && GridBar.MouseClicked(RenderUtil.ToRealPixels(Event.x()), RenderUtil.ToRealPixels(Event.y()))) {
            EditGrid.Chosen.Value = GridBar.Selected();
            return true;
        }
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
        val Left: Int = RenderUtil.ToRealPixels(Event.x()) - OffsetX;
        val Top: Int = RenderUtil.ToRealPixels(Event.y()) - OffsetY;
        val Bounds: IntArray = Element.Bounds();
        val Screen: Window = minecraft.window;
        when {
            Resizing -> Resize(Element, if (Event.hasShiftDown()) Left else EditGrid.SnapEdge(Left, Screen.width), Top);
            Event.hasShiftDown() -> Element.Move(Left, Top);
            else -> Element.Move(EditGrid.SnapStart(Left, Bounds[0], Screen.width), EditGrid.SnapStart(Top, Bounds[1], Screen.height));
        };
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
        Rescale(Element, (Element.Size + if (Vertical > 0) SIZE_STEP else -SIZE_STEP).coerceIn(Element.Sizes));
        return true;
    }

    private fun Rescale(Element: HUDElement, Size: Int) {
        val Left: Int = Element.Left();
        val Top: Int = Element.Top();
        val Old: IntArray = Element.Bounds();
        Element.Size = Size;
        val New: IntArray = Element.Bounds();
        val KeptLeft: Int = if (EditGrid.IsNearStart(Left, Old[0], minecraft.window.width)) Left else Left + Old[0] - New[0];
        val KeptTop: Int = if (EditGrid.IsNearStart(Top, Old[1], minecraft.window.height)) Top else Top + Old[1] - New[1];
        if (KeptLeft != Element.Left() || KeptTop != Element.Top()) Element.Move(KeptLeft, KeptTop);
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

    private fun DrawGrid(Graphics: GuiGraphicsExtractor) {
        val Width: Int = minecraft.window.width;
        val Height: Int = minecraft.window.height;
        val Color: Int = RenderUtil.WithAlpha(ThemeUtil.FOREGROUND, if (Dragging != null) GRID_DRAG_OPACITY else GRID_OPACITY);
        for (X: Int in EditGrid.Lines(Width)) {
            Graphics.fill(X, 0, X + 1, Height, Color);
            Graphics.fill(Width - X - 1, 0, Width - X, Height, Color);
        }
        for (Y: Int in EditGrid.Lines(Height)) {
            Graphics.fill(0, Y, Width, Y + 1, Color);
            Graphics.fill(0, Height - Y - 1, Width, Height - Y, Color);
        }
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
