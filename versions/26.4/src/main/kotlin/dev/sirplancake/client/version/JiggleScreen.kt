package dev.sirplancake.client.version;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

abstract class JiggleScreen(Title: Component) : Screen(Title) {
    protected abstract fun DrawBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int);

    protected open fun DrawForeground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
    }

    final override fun extractBackground(Graphics: GuiGraphicsExtractor) {
        DrawBackground(Graphics, Graphics.mouseX(), Graphics.mouseY());
    }

    final override fun extractRenderState(Graphics: GuiGraphicsExtractor) {
        super.extractRenderState(Graphics);
        DrawForeground(Graphics, Graphics.mouseX(), Graphics.mouseY());
    }
}