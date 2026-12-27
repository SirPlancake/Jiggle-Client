package dev.sirplancake.client.module.dungeons.misc;

import net.minecraft.ChatFormatting;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import kotlin.math.abs;

enum class WitherDragon(val Label: String, val Color: Int, val Shade: ChatFormatting, val Spawn: Vec3, val Area: AABB) {
    FLAME("Flame", 0xFFFFAA00.toInt(), ChatFormatting.GOLD, Vec3(85.0, 18.0, 56.0), AABB(72.0, 8.0, 47.0, 102.0, 28.0, 77.0)),
    APEX("Apex", 0xFF55FF55.toInt(), ChatFormatting.GREEN, Vec3(27.0, 18.0, 94.0), AABB(7.0, 8.0, 80.0, 37.0, 28.0, 110.0)),
    POWER("Power", 0xFFFF5555.toInt(), ChatFormatting.RED, Vec3(27.0, 18.0, 59.0), AABB(14.5, 13.0, 45.5, 39.5, 28.0, 70.5)),
    ICE("Ice", 0xFF55FFFF.toInt(), ChatFormatting.AQUA, Vec3(84.0, 18.0, 94.0), AABB(71.5, 13.0, 82.5, 96.5, 26.0, 107.5)),
    SOUL("Soul", 0xFFAA55FF.toInt(), ChatFormatting.LIGHT_PURPLE, Vec3(56.0, 18.0, 125.0), AABB(45.5, 13.0, 113.5, 68.5, 23.0, 136.5));

    companion object {
        private const val REACH: Double = 3.0;

        fun At(X: Double, Z: Double): WitherDragon? {
            return entries.firstOrNull {
                Dragon: WitherDragon -> abs(Dragon.Spawn.x - X) <= REACH && abs(Dragon.Spawn.z - Z) <= REACH;
            };
        }

        fun First(Waiting: Collection<WitherDragon>, Role: String?): WitherDragon? {
            return if (Role in FROM_FLAME) Waiting.minOrNull() else Waiting.maxOrNull();
        }

        private val FROM_FLAME: Set<String> = setOf("Berserk", "Mage", "Healer");
    }
}
