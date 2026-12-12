package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;

object Hypixel {
    private val LEVEL: Regex = Regex("^Hypixel Level: ([\\d,]+)");
    private var LastLevel: Int? = null;

    fun GetLevel(): Int? {
        if (!HypixelUtil.IsHypixel()) return null;
        LastLevel = HypixelUtil.FindNumber(HypixelUtil.GetSidebar(), LEVEL)?.toInt() ?: LastLevel;
        return LastLevel;
    }
}
