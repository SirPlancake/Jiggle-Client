package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.misc.render.CustomHotbarModule;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;

object AirHUD : BarHUD("air_bar", "Air", 24, CustomHotbarModule.Air, BarReading("Air", 0.6f, AirHUD.COLOR), OnRight = true) {
    const val COLOR: Int = 0xFF0891B2.toInt();

    override fun Applies(Mode: MultiPlayerGameMode, Self: LocalPlayer): Boolean {
        return Mode.canHurtPlayer() && (Self.isUnderWater || Self.airSupply < Self.maxAirSupply);
    }

    override fun Read(Self: LocalPlayer): BarReading {
        return BarReading("Air", Self.airSupply / Self.maxAirSupply.toFloat(), COLOR);
    }
}
