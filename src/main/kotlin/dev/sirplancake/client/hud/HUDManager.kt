package dev.sirplancake.client.hud;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.screen.GUIEditScreen;
import dev.sirplancake.client.util.RenderUtil;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

object HUDManager {
    val ELEMENTS: List<HUDElement> = listOf(DungeonScoreHUD);

    fun Register() {
        for (Element: HUDElement in ELEMENTS) {
            HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, Element.ID)) {
                Graphics: GuiGraphicsExtractor, _ -> Render(Element, Graphics);
            };
        }
    }

    fun ElementAt(X: Int, Y: Int): HUDElement? {
        return ELEMENTS.lastOrNull {
            Element: HUDElement -> Element.Contains(X, Y);
        };
    }

    private fun Render(Element: HUDElement, Graphics: GuiGraphicsExtractor) {
        if (Minecraft.getInstance().gui.screen() is GUIEditScreen || !Element.Visible()) return;
        RenderUtil.BeginHighResolution(Graphics);
        Element.Draw(Graphics, Element.Left(), Element.Top());
        RenderUtil.EndHighResolution(Graphics);
    }
}
