package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.mining.render.CommissionsModule;

object CommissionsHUD : PanelHUD("commissions", "Commissions", 0, 0, 100) {
    override fun Editable(): Boolean {
        return CommissionsModule.Enabled;
    }

    override fun Visible(): Boolean {
        return CommissionsModule.IsShown();
    }

    override fun Lines(): List<PanelLine> {
        return CommissionsModule.Lines();
    }

    override fun Sample(): List<PanelLine> {
        return CommissionsModule.Sample();
    }
}
