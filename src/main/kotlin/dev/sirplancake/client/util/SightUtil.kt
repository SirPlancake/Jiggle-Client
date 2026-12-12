package dev.sirplancake.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

object SightUtil {
    private const val SAMPLES: Int = 3;
    private const val SAMPLE_CENTER: Double = 0.5;

    fun CanSee(Target: Entity): Boolean {
        for (Step: Int in 0 until SAMPLES) {
            val Point: Vec3 = Vec3(Target.x, Target.y + Target.bbHeight * (Step + SAMPLE_CENTER) / SAMPLES, Target.z);
            if (Clip(Point)?.type == HitResult.Type.MISS) return true;
        }
        return false;
    }

    fun CanSee(Spot: BlockPos, Point: Vec3): Boolean {
        val Hit: HitResult = Clip(Point) ?: return false;
        return Hit.type == HitResult.Type.MISS || (Hit is BlockHitResult && Hit.blockPos == Spot);
    }

    private fun Clip(Point: Vec3): HitResult? {
        val Viewer: LocalPlayer = Minecraft.getInstance().player ?: return null;
        return Viewer.level().clip(ClipContext(Viewer.eyePosition, Point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, Viewer));
    }
}
