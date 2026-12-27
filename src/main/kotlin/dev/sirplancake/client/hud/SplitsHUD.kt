package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.dungeons.misc.RunSplitsModule;

object SplitsHUD : PanelHUD("run_splits", "Run Splits", BESIDE_MAP, 0, 85) {
    override fun Editable(): Boolean {
        return RunSplitsModule.Enabled;
    }

    override fun Visible(): Boolean {
        return RunSplitsModule.IsRunning();
    }

    override fun Lines(): List<PanelLine> {
        return RunSplitsModule.Lines();
    }

    override fun Sample(): List<PanelLine> {
        return RunSplitsModule.Sample();
    }
}
