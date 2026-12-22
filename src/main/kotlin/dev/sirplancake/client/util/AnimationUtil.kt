package dev.sirplancake.client.util;

import kotlin.math.exp;

object AnimationUtil {
    private const val OVERSHOOT: Float = 1.70158f;

    fun SecondsSince(Nanos: Long): Float {
        return (System.nanoTime() - Nanos) / 1_000_000_000.0f;
    }

    fun EaseOutCubic(Progress: Float): Float {
        val Left: Float = 1.0f - Progress.coerceIn(0.0f, 1.0f);
        return 1.0f - Left * Left * Left;
    }

    fun EaseOutBack(Progress: Float): Float {
        val Back: Float = Progress.coerceIn(0.0f, 1.0f) - 1.0f;
        return 1.0f + (OVERSHOOT + 1.0f) * Back * Back * Back + OVERSHOOT * Back * Back;
    }

    fun Approach(Current: Float, Target: Float, Rate: Float, Seconds: Float): Float {
        return Current + (Target - Current) * (1.0f - exp(-Rate * Seconds));
    }
}
