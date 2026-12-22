package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.util.hypixel.Dungeon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

class DeviceArea(private val Center: Vec3) {
    companion object {
        private const val REACH: Double = 10.0;
        private const val FLOOR: Char = '7';
    }

    fun IsNear(): Boolean {
        val Self: LocalPlayer = Minecraft.getInstance().player ?: return false;
        return Self.position().distanceTo(Center) <= REACH && Dungeon.GetFloor()?.last() == FLOOR;
    }
}
