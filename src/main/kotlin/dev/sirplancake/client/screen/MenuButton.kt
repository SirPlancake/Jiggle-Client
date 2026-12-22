package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.cursor.CursorTypes;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.version.Textures;
import dev.sirplancake.client.version.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.FriendsButton;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

class MenuButton(val Widget: AbstractWidget) {
    companion object {
        private const val RADIUS: Int = 12;
        private const val ICON_SIZE: Int = 20;
        private const val HOVER_RATE: Float = 16.0f;
        private const val IDLE_OPACITY: Float = 0.6f;
        private const val HOVER_OPACITY: Float = 0.8f;
        private val MOD_MENU_BUTTONS: Set<String> = setOf("SmallModMenuButtonWidget", "ModMenuButtonWidget");
        private val ROW_KEYS: Set<String> = setOf("menu.singleplayer", "menu.multiplayer", "menu.online", "menu.playdemo", "menu.resetdemo");
    }

    private val Key: String? = (Widget.message.contents as? TranslatableContents)?.key;
    private val IconName: String? = when {
        Widget is FriendsButton -> "users";
        Widget.javaClass.simpleName in MOD_MENU_BUTTONS -> "puzzle";
        Key == "menu.options" -> "settings";
        Key == "options.language" -> "languages";
        Key == "options.accessibility" -> "accessibility";
        Key == "menu.quit" -> "power";
        else -> null;
    };
    private val Icon: Identifier? = IconName?.let {
        Name: String -> Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/" + Name + ".png");
    };
    val Small: Boolean = Icon != null;
    val Allowed: Boolean = Icon != null || Key in ROW_KEYS;
    val Order: Int = when (IconName) {
        "settings" -> 0;
        "languages" -> 1;
        "accessibility" -> 2;
        "power" -> 4;
        else -> 3;
    };
    private var Hover: Float = 0.0f;
    private var LastFrame: Long = System.nanoTime();

    fun Hint(MouseX: Int, MouseY: Int): String? {
        return if (Small && IsHovered(MouseX, MouseY)) Widget.message.string.removeSuffix("...") else null;
    }

    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (!Widgets.Visible(Widget)) return;
        val Hovered: Boolean = IsHovered(MouseX, MouseY);
        if (Hovered && Widget.active) Graphics.requestCursor(CursorTypes.POINTING_HAND);
        UpdateHover(Hovered || Widget.isFocused);
        val Left: Int = RenderUtil.ToRealPixels(Widget.x.toDouble());
        val Top: Int = RenderUtil.ToRealPixels(Widget.y.toDouble());
        val Right: Int = RenderUtil.ToRealPixels((Widget.x + Widget.width).toDouble());
        val Bottom: Int = RenderUtil.ToRealPixels((Widget.y + Widget.height).toDouble());
        val Border: Int = ARGB.srgbLerp(Hover, ThemeUtil.BORDER, ThemeUtil.RING);
        val Fill: Int = RenderUtil.WithAlpha(ThemeUtil.CARD, IDLE_OPACITY + (HOVER_OPACITY - IDLE_OPACITY) * Hover);
        val Color: Int = if (Widget.active) ThemeUtil.FOREGROUND else ThemeUtil.MUTED_FOREGROUND;
        RenderUtil.BeginHighResolution(Graphics);
        RenderUtil.RoundedBox(Graphics, Left, Top, Right, Bottom, RenderUtil.ScalePixels(RADIUS), Border, Fill);
        if (Icon == null) {
            RenderUtil.CenteredText(Graphics, Minecraft.getInstance().font, Widget.message.string, (Left + Right) / 2.0f, (Top + Bottom) / 2.0f, Color);
        } else {
            val Size: Int = RenderUtil.ScalePixels(ICON_SIZE);
            Textures.Draw(Graphics, Icon, (Left + Right - Size) / 2, (Top + Bottom - Size) / 2, 0.0f, 0.0f, Size, Size, Size, Size, Color);
        }
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun IsHovered(MouseX: Int, MouseY: Int): Boolean {
        return Widgets.Visible(Widget) && MouseX >= Widget.x && MouseX < Widget.x + Widget.width && MouseY >= Widget.y && MouseY < Widget.y + Widget.height;
    }

    private fun UpdateHover(Hovered: Boolean) {
        val Target: Float = if (Hovered && Widget.active) 1.0f else 0.0f;
        Hover = AnimationUtil.Approach(Hover, Target, HOVER_RATE, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
    }
}
