package dev.sirplancake.client.hud;

import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.util.RenderUtil;
import kotlin.math.abs;
import kotlin.math.roundToInt;

object EditGrid {
    private const val NORMAL: Int = 16;
    private const val CENTER_SLACK: Int = 2;
    private const val REACH: Int = 10;
    private val SHARES: List<Float> = listOf(0.5f, 1.0f, 2.0f);
    val NAMES: List<String> = listOf("Small Grid", "Normal Grid", "Big Grid");
    val Chosen: IntSetting = IntSetting("grid", 1, NAMES.indices);

    fun Lines(Screen: Int): List<Int> {
        return (1..(Screen / 2.0f / Step()).toInt()).map(::Line);
    }

    fun SnapEdge(Edge: Int, Screen: Int): Int {
        return if (Edge <= Screen / 2) Nearest(Edge) else Screen - Nearest(Screen - Edge);
    }

    fun SnapStart(Start: Int, Length: Int, Screen: Int): Int {
        val Middle: Int = (Screen - Length) / 2;
        if (abs(Start - Middle) <= Step() / 2) return Middle;
        return if (IsNearStart(Start, Length, Screen)) Nearest(Start) else Screen - Nearest(Screen - Start - Length) - Length;
    }

    fun SnapBeside(Start: Int, Length: Int, Spans: List<IntRange>, Gap: Int, Screen: Int): Int {
        return Spans.flatMap {
            Span: IntRange -> listOf(Span.first, Span.last - Length, (Span.first + Span.last - Length) / 2, Span.last + Gap, Span.first - Gap - Length);
        }.filter {
            Spot: Int -> IsNear(Spot, Start);
        }.minByOrNull {
            Spot: Int -> abs(Spot - Start);
        } ?: SnapStart(Start, Length, Screen);
    }

    fun IsNear(Spot: Int, Start: Int): Boolean {
        return abs(Spot - Start) <= RenderUtil.ScalePixels(REACH);
    }

    fun KeepStart(Start: Int, Old: Int, New: Int, Screen: Int): Int {
        if (abs(Start * 2 + Old - Screen) <= CENTER_SLACK) return (Screen - New) / 2;
        return if (IsNearStart(Start, Old, Screen)) Start else Start + Old - New;
    }

    private fun IsNearStart(Start: Int, Length: Int, Screen: Int): Boolean {
        return Start <= Screen - Start - Length;
    }

    private fun Nearest(Offset: Int): Int {
        return Line((Offset / Step()).roundToInt());
    }

    private fun Line(Index: Int): Int {
        return (Index * Step()).roundToInt();
    }

    private fun Step(): Float {
        return RenderUtil.ScalePixels(NORMAL) * SHARES[Chosen.Value];
    }
}
