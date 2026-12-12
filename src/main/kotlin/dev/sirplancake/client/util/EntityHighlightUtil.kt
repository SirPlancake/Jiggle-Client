package dev.sirplancake.client.util;

import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;

object EntityHighlightUtil {
    private val HIGHLIGHTS: MutableMap<Int, Int> = mutableMapOf();

    fun Set(Target: Entity, Color: Int) {
        HIGHLIGHTS[Target.id] = Color;
    }

    fun Remove(Target: Entity) {
        HIGHLIGHTS.remove(Target.id);
    }

    fun Outline(Target: Entity, Vanilla: Int): Int {
        val Color: Int = HIGHLIGHTS[Target.id] ?: return Vanilla;
        return if (SightUtil.CanSee(Target)) ARGB.opaque(Color) else Vanilla;
    }
}
