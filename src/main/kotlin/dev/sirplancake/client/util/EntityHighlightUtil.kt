package dev.sirplancake.client.util;

import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;

object EntityHighlightUtil {
    private val HIGHLIGHTS: MutableMap<Int, Highlight> = mutableMapOf();
    private val LAYERS: MutableMap<Any, Map<Int, Int>> = linkedMapOf();
    private val AIMED: MutableMap<Int, Int> = mutableMapOf();

    private class Highlight(val Color: Int, val ThroughWalls: Boolean);

    fun Set(Target: Entity, Color: Int, ThroughWalls: Boolean = false) {
        HIGHLIGHTS[Target.id] = Highlight(Color, ThroughWalls);
    }

    fun Remove(Target: Entity) {
        HIGHLIGHTS.remove(Target.id);
    }

    fun SetLayer(Owner: Any, Colors: Map<Int, Int>) {
        LAYERS[Owner] = Colors;
    }

    fun Aim(Target: Entity, Color: Int) {
        AIMED[Target.id] = Color;
    }

    fun ClearAim() {
        AIMED.clear();
    }

    fun Glows(Target: Entity): Boolean {
        if (Target.id in AIMED) return true;
        val Found: Highlight = HIGHLIGHTS[Target.id] ?: return LayerColor(Target) != null;
        return Found.ThroughWalls || SightUtil.CanSee(Target);
    }

    fun Outline(Target: Entity, Vanilla: Int): Int {
        AIMED[Target.id]?.let {
            Color: Int -> return ARGB.opaque(Color);
        };
        val Found: Highlight = HIGHLIGHTS[Target.id] ?: return LayerColor(Target) ?: Vanilla;
        return if (Found.ThroughWalls || SightUtil.CanSee(Target)) ARGB.opaque(Found.Color) else Vanilla;
    }

    private fun LayerColor(Target: Entity): Int? {
        return LAYERS.values.firstNotNullOfOrNull {
            Colors: Map<Int, Int> -> Colors[Target.id];
        }?.let(ARGB::opaque);
    }
}
