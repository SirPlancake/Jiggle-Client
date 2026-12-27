package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.dungeons.misc.MaskTimersModule;

object MasksHUD : PanelHUD("mask_timers", "Mask Timers", EDGE_X, BESIDE_MAP, 0) {
    override fun Editable(): Boolean {
        return MaskTimersModule.Enabled;
    }

    override fun Visible(): Boolean {
        return MaskTimersModule.IsShown();
    }

    override fun Lines(): List<PanelLine> {
        return MaskTimersModule.Lines();
    }

    override fun Sample(): List<PanelLine> {
        return MaskTimersModule.Sample();
    }
}
