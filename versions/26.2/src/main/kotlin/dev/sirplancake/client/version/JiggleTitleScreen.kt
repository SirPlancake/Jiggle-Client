package dev.sirplancake.client.version;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.TitleScreen;

abstract class JiggleTitleScreen : TitleScreen() {
    protected abstract fun DrawBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int);

    protected abstract fun DrawButtons(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int);

    protected open fun DrawForeground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
    }

    final override fun extractBackground(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Delta: Float) {
        DrawBackground(Graphics, MouseX, MouseY);
    }

    final override fun extractRenderState(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int, Delta: Float) {
        DrawButtons(Graphics, MouseX, MouseY);
        super.extractRenderState(Graphics, MouseX, MouseY, Delta);
        DrawForeground(Graphics, MouseX, MouseY);
    }
}