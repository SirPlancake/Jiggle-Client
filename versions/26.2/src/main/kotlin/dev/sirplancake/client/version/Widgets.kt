package dev.sirplancake.client.version;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.Identifier;

object Widgets {
    fun Visible(Widget: AbstractWidget): Boolean {
        return Widget.visible;
    }

    fun SetVisible(Widget: AbstractWidget, Shown: Boolean) {
        Widget.visible = Shown;
    }

    fun AfterDraw(Open: Screen, Action: (GuiGraphicsExtractor) -> Unit) {
        ScreenEvents.afterExtract(Open).register {
            _: Screen, Graphics: GuiGraphicsExtractor, _: Int, _: Int, _: Float -> Action(Graphics);
        };
    }

    fun AddHUD(ID: Identifier, Action: (GuiGraphicsExtractor) -> Unit) {
        HudElementRegistry.addLast(ID) {
            Graphics: GuiGraphicsExtractor, _ -> Action(Graphics);
        };
    }

    fun HideHUD(ID: Identifier, Hidden: () -> Boolean) {
        HudElementRegistry.replaceElement(ID) {
            Original: HudElement -> HudElement {
                Graphics: GuiGraphicsExtractor, Delta: DeltaTracker -> if (!Hidden()) Original.extractRenderState(Graphics, Delta);
            };
        };
    }
}