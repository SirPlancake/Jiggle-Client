package dev.sirplancake.client.screen;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.mixin.ScreenAccessor;
import dev.sirplancake.client.util.PlasmaUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.version.JiggleTitleScreen;
import dev.sirplancake.client.version.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;

class MainMenuScreen : JiggleTitleScreen() {
    companion object {
        private const val BUTTON_WIDTH: Int = 320;
        private const val BUTTON_HEIGHT: Int = 44;
        private const val BUTTON_GAP: Int = 10;
        private const val TITLE_SPACE: Int = 70;
        private const val TITLE_GROWTH: Float = 2.5f;
        private const val BOX_PADDING: Int = 16;

        fun Replace(Next: Screen?): Screen? {
            val IsVanillaTitle: Boolean = Next is TitleScreen && Next !is MainMenuScreen;
            val IsNoScreen: Boolean = Next == null && Minecraft.getInstance().level == null;
            return if (IsVanillaTitle || IsNoScreen) MainMenuScreen() else Next;
        }
    }

    private val Tooltip: MenuTooltip = MenuTooltip();
    private var Buttons: List<MenuButton> = listOf();
    private var ArrangedWidgets: List<AbstractWidget> = listOf();
    private var Menu: Box = Box(0, 0, 0, 0);
    private var TitleCenter: Int = 0;

    override fun init() {
        super.init();
        ArrangedWidgets = listOf();
    }

    override fun DrawBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        val Found: List<AbstractWidget> = children().filterIsInstance<AbstractWidget>();
        if (Found != ArrangedWidgets) Arrange(Found);
        PlasmaUtil.Draw(Graphics, width, height);
        Menu.Draw(Graphics);
    }

    override fun DrawButtons(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        Buttons.forEach {
            Button: MenuButton -> Button.Draw(Graphics, MouseX, MouseY);
        };
    }

    override fun DrawForeground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        RenderUtil.BeginHighResolution(Graphics);
        PlasmaUtil.CenteredText(Graphics, font, JiggleClient.NAME, minecraft.window.width / 2.0f, RenderUtil.ToRealPixels(TitleCenter.toDouble()).toFloat(), 1.0f, RenderUtil.TextScale() * TITLE_GROWTH);
        RenderUtil.EndHighResolution(Graphics);
        val Hint: String? = Buttons.firstNotNullOfOrNull {
            Button: MenuButton -> Button.Hint(MouseX, MouseY);
        };
        Tooltip.Draw(Graphics, Hint, RenderUtil.ToRealPixels(MouseX.toDouble()), RenderUtil.ToRealPixels(MouseY.toDouble()));
    }

    override fun keyPressed(Event: KeyEvent): Boolean {
        if (!JiggleKeys.OPEN_MENU.matches(Event)) return super.keyPressed(Event);
        minecraft.gui.setScreen(ConfigScreen(this));
        return true;
    }

    private fun Arrange(Found: List<AbstractWidget>) {
        ArrangedWidgets = Found;
        Found.filterIsInstance<PlainTextButton>().forEach {
            Copyright: PlainTextButton -> Widgets.SetVisible(Copyright, false);
        };
        val (Kept: List<MenuButton>, Blocked: List<MenuButton>) = Found.filter {
            Widget: AbstractWidget -> Widgets.Visible(Widget) && !Widget.message.string.startsWith("<essential_");
        }.sortedWith(compareBy({
            Widget: AbstractWidget -> Widget.y;
        }, {
            Widget: AbstractWidget -> Widget.x;
        })).map {
            Widget: AbstractWidget -> MenuButton(Widget);
        }.partition {
            Button: MenuButton -> Button.Allowed;
        };
        Blocked.forEach {
            Button: MenuButton ->
            Widgets.SetVisible(Button.Widget, false);
            Button.Widget.active = false;
        };
        Buttons = Kept;
        (this as Screen as ScreenAccessor).Renderables().removeAll(Buttons.map {
            Button: MenuButton -> Button.Widget;
        }.toSet());
        val (Shortcuts: List<MenuButton>, Rows: List<MenuButton>) = Buttons.partition {
            Button: MenuButton -> Button.Small;
        };
        val ButtonWidth: Int = ToGuiPixels(BUTTON_WIDTH);
        val ButtonHeight: Int = ToGuiPixels(BUTTON_HEIGHT);
        val Gap: Int = ToGuiPixels(BUTTON_GAP);
        val Step: Int = ButtonHeight + Gap;
        val TitleHeight: Int = ToGuiPixels(TITLE_SPACE);
        val Padding: Int = ToGuiPixels(BOX_PADDING);
        val ContentHeight: Int = TitleHeight + Step * Rows.size + ButtonHeight;
        val Left: Int = (width - ButtonWidth) / 2;
        val Top: Int = (height - ContentHeight) / 2;
        Menu = Box(Left - Padding, Top - Padding, ButtonWidth + Padding * 2, ContentHeight + Padding * 2);
        TitleCenter = Top + (TitleHeight - Padding) / 2;
        Rows.forEachIndexed {
            Index: Int, Button: MenuButton ->
            Button.Widget.setPosition(Left, Top + TitleHeight + Step * Index);
            Button.Widget.setSize(ButtonWidth, ButtonHeight);
        };
        Shortcuts.sortedBy {
            Button: MenuButton -> Button.Order;
        }.forEachIndexed {
            Index: Int, Button: MenuButton ->
            val Start: Int = Left + (ButtonWidth + Gap) * Index / Shortcuts.size;
            val End: Int = Left + (ButtonWidth + Gap) * (Index + 1) / Shortcuts.size - Gap;
            Button.Widget.setPosition(Start, Top + TitleHeight + Step * Rows.size);
            Button.Widget.setSize(End - Start, ButtonHeight);
        };
    }

    private fun ToGuiPixels(Value: Int): Int {
        return RenderUtil.ScalePixels(Value) / minecraft.window.guiScale;
    }
}
