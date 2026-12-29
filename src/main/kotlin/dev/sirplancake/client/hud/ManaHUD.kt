package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.misc.render.CustomHotbarModule;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.hypixel.ActionBar;
import dev.sirplancake.client.util.hypixel.Stat;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;

object ManaHUD : BarHUD("mana_bar", "Mana", 13, CustomHotbarModule.Mana, BarReading("840/1,200", 0.7f, ManaHUD.COLOR), OnRight = true) {
    const val COLOR: Int = 0xFF2563EB.toInt();
    private const val HUNGER_COLOR: Int = 0xFFB45309.toInt();
    private const val MOST_FOOD: Int = 20;

    override fun Applies(Mode: MultiPlayerGameMode, Self: LocalPlayer): Boolean {
        return Mode.canHurtPlayer() && (ActionBar.Mana() != null || !HypixelUtil.IsSkyBlock());
    }

    override fun Read(Self: LocalPlayer): BarReading {
        val Known: Stat? = ActionBar.Mana();
        if (Known != null) return BarReading(Known.Text, Known.Share, COLOR);
        val Food: Int = Self.foodData.foodLevel;
        return BarReading(Food.toString() + "/" + MOST_FOOD, Food / MOST_FOOD.toFloat(), HUNGER_COLOR);
    }
}
