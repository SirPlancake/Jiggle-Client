package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.misc.render.PetPanelModule;

object PetHUD : PanelHUD("pet_panel", "Pet Panel", -MARGIN, 0, 75, 1.0) {
    override fun Editable(): Boolean {
        return PetPanelModule.Enabled;
    }

    override fun Visible(): Boolean {
        return PetPanelModule.IsShown();
    }

    override fun Lines(): List<PanelLine> {
        return PetPanelModule.Lines();
    }

    override fun Sample(): List<PanelLine> {
        return PetPanelModule.Sample();
    }
}
