package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.dungeons.misc.MaskTimersModule;

object MasksHUD : PanelHUD("mask_timers", "Mask Timers", 0, UNDER_MAP, 100) {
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
