package dev.sirplancake.client.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

object EntityHighlightUtil {
    private const val SIGHT_SAMPLES: Int = 3;
    private const val SAMPLE_CENTER: Double = 0.5;
    private val HIGHLIGHTS: MutableMap<Int, Int> = mutableMapOf();

    fun Set(Target: Entity, Color: Int) {
        HIGHLIGHTS[Target.id] = Color;
    }

    fun Remove(Target: Entity) {
        HIGHLIGHTS.remove(Target.id);
    }

    fun Outline(Target: Entity, Vanilla: Int): Int {
        val Color: Int = HIGHLIGHTS[Target.id] ?: return Vanilla;
        val Viewer: LocalPlayer = Minecraft.getInstance().player ?: return Vanilla;
        for (Step: Int in 0 until SIGHT_SAMPLES) {
            val Point: Vec3 = Vec3(Target.x, Target.y + Target.bbHeight * (Step + SAMPLE_CENTER) / SIGHT_SAMPLES, Target.z);
            val Hit: HitResult = Viewer.level().clip(ClipContext(Viewer.eyePosition, Point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, Viewer));
            if (Hit.type == HitResult.Type.MISS) return ARGB.opaque(Color);
        }
        return Vanilla;
    }
}
