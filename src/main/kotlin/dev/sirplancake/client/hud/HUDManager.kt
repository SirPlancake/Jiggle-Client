package dev.sirplancake.client.hud;

import dev.sirplancake.client.hud.chat.ChatHUD;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.screen.GUIEditScreen;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.version.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

object HUDManager {
    val ELEMENTS: List<HUDElement> = listOf(DungeonMapHUD, ChatHUD, SplitsHUD, MasksHUD, CommissionsHUD, PetHUD, HotbarHUD, HealthHUD, ManaHUD, ExperienceHUD, AirHUD);

    fun Register() {
        for (Element: HUDElement in ELEMENTS) {
            Widgets.AddHUD(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, Element.ID)) {
                Graphics: GuiGraphicsExtractor -> Render(Element, Graphics);
            };
        }
    }

    fun Editable(): List<HUDElement> {
        return ELEMENTS.filter(HUDElement::Editable);
    }

    fun ElementAt(X: Int, Y: Int): HUDElement? {
        return Editable().lastOrNull {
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
