package dev.sirplancake.client.screen;

import dev.sirplancake.client.config.ConfigManager;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.hud.HUDElement;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import kotlin.math.roundToInt;

class GUIEditScreen : Screen(Component.literal("Edit GUI")) {
    companion object {
        private const val LEFT_BUTTON: Int = 0;
        private const val RADIUS: Int = 8;
        private const val GRID_SIZE: Int = 16;
        private const val GRID_OPACITY: Float = 0.05f;
        private const val GRID_DRAG_OPACITY: Float = 0.1f;
        private const val PLACEHOLDER_OPACITY: Float = 0.85f;
        private const val SIZE_STEP: Int = 5;
    }

    private var Dragging: HUDElement? = null;
    private var OffsetX: Int = 0;
    private var OffsetY: Int = 0;

    override fun removed() {
        ConfigManager.Save();
        super.removed();
    }

    override fun extractBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Delta: Float) {
    }

    override fun extractRenderState(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Delta: Float) {
        super.extractRenderState(Graphics, MouseX, MouseY, Delta);
        val Hovered: HUDElement? = Dragging ?: ElementAt(MouseX.toDouble(), MouseY.toDouble());
        RenderUtil.BeginHighResolution(Graphics);
        DrawGrid(Graphics);
        for (Element: HUDElement in HUDManager.ELEMENTS) DrawElement(Graphics, Element, Element === Hovered);
        RenderUtil.EndHighResolution(Graphics);
        if (Hovered != null) Graphics.requestCursor(CursorTypes.RESIZE_ALL);
    }

    override fun mouseClicked(Event: MouseButtonEvent, DoubleClick: Boolean): Boolean {
        val Element: HUDElement? = ElementAt(Event.x(), Event.y());
        if (Event.button() != LEFT_BUTTON || Element == null) return super.mouseClicked(Event, DoubleClick);
        Dragging = Element;
        OffsetX = RenderUtil.ToRealPixels(Event.x()) - Element.Left();
        OffsetY = RenderUtil.ToRealPixels(Event.y()) - Element.Top();
        return true;
    }

    override fun mouseDragged(Event: MouseButtonEvent, DeltaX: Double, DeltaY: Double): Boolean {
        val Element: HUDElement = Dragging ?: return super.mouseDragged(Event, DeltaX, DeltaY);
        val Free: Boolean = Event.hasShiftDown();
        Element.Move(Snap(RenderUtil.ToRealPixels(Event.x()) - OffsetX, Free), Snap(RenderUtil.ToRealPixels(Event.y()) - OffsetY, Free));
        return true;
    }

    override fun mouseReleased(Event: MouseButtonEvent): Boolean {
        Dragging = null;
        return super.mouseReleased(Event);
    }

    override fun mouseScrolled(MouseX: Double, MouseY: Double, Horizontal: Double, Vertical: Double): Boolean {
        val Element: HUDElement? = ElementAt(MouseX, MouseY);
        if (Vertical == 0.0 || Element == null) return super.mouseScrolled(MouseX, MouseY, Horizontal, Vertical);
        Element.Size += if (Vertical > 0) SIZE_STEP else -SIZE_STEP;
        return true;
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
        if (Element.Visible()) Element.Draw(Graphics, Left, Top) else DrawPlaceholder(Graphics, Element.Label, Left, Top, Bounds);
        if (Hovered) DrawOutline(Graphics, Left, Top, Left + Bounds[0], Top + Bounds[1]);
    }

    private fun DrawPlaceholder(Graphics: GuiGraphicsExtractor, Label: String, Left: Int, Top: Int, Bounds: IntArray) {
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Bounds[0], Top + Bounds[1], RenderUtil.ScalePixels(RADIUS), ThemeUtil.BORDER, RenderUtil.WithAlpha(ThemeUtil.CARD, PLACEHOLDER_OPACITY));
        RenderUtil.CenteredText(Graphics, font, Label, Left + Bounds[0] / 2.0f, Top + Bounds[1] / 2.0f, ThemeUtil.MUTED_FOREGROUND);
    }

    private fun DrawOutline(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Bottom: Int) {
        val Thickness: Int = RenderUtil.ScalePixels(1);
        Graphics.fill(Left - Thickness, Top - Thickness, Right + Thickness, Top, ThemeUtil.RING);
        Graphics.fill(Left - Thickness, Bottom, Right + Thickness, Bottom + Thickness, ThemeUtil.RING);
        Graphics.fill(Left - Thickness, Top, Left, Bottom, ThemeUtil.RING);
        Graphics.fill(Right, Top, Right + Thickness, Bottom, ThemeUtil.RING);
    }
}
