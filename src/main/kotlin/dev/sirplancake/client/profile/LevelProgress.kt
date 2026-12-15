package dev.sirplancake.client.profile;

class LevelProgress(val Level: Int, val Current: Double, val Needed: Double, val Complete: Boolean = false) {
    val Maxed: Boolean = Needed <= 0.0;
    val Share: Float = if (Maxed) 1.0f else (Current / Needed).toFloat().coerceIn(0.0f, 1.0f);

    fun Exact(): Double {
        return if (Maxed) Level.toDouble() else Level + Share.toDouble();
    }
}
