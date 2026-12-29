package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.misc.render.CustomHotbarModule;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;

object ExperienceHUD : BarHUD("experience_bar", "XP", 2, CustomHotbarModule.Experience, BarReading("Level 32", 0.4f, ExperienceHUD.COLOR), Wide = true) {
    const val COLOR: Int = 0xFF16A34A.toInt();

    override fun Applies(Mode: MultiPlayerGameMode, Self: LocalPlayer): Boolean {
        return Mode.hasExperience();
    }

    override fun Read(Self: LocalPlayer): BarReading {
        return BarReading("Level " + Self.experienceLevel, Self.experienceProgress, COLOR);
    }
}
