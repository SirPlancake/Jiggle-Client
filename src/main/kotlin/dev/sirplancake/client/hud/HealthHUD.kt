package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.misc.render.CustomHotbarModule;
import dev.sirplancake.client.util.hypixel.ActionBar;
import net.minecraft.client.player.LocalPlayer;
import kotlin.math.ceil;

object HealthHUD : BarHUD("health_bar", "Health", 13, CustomHotbarModule.Health, BarReading("2,450/2,450", 1.0f, HealthHUD.COLOR)) {
    const val COLOR: Int = 0xFFDC2626.toInt();

    override fun Read(Self: LocalPlayer): BarReading {
        val Plain: String = ceil(Self.health).toInt().toString() + "/" + ceil(Self.maxHealth).toInt();
        return BarReading(ActionBar.Health()?.Text ?: Plain, Self.health / Self.maxHealth, COLOR);
    }
}
