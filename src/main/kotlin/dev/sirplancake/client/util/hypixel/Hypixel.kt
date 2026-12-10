package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;

object Hypixel {
    private var LastLevel: Int? = null;

    fun GetLevel(): Int? {
        if (!HypixelUtil.IsHypixel()) return null;
        LastLevel = Number(HypixelUtil.GetSidebar(), Regex("^Hypixel Level: ([\\d,]+)"))?.toInt() ?: LastLevel;
        return LastLevel;
    }

    fun GetSkyBlockLevel(): Int? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return Number(HypixelUtil.GetTabList(), Regex("^SB Level: \\[(\\d+)]"))?.toInt();
    }

    fun GetIsland(): String? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return HypixelUtil.Find(HypixelUtil.GetTabList(), Regex("^(?:Area|Dungeon): (.+)$"))?.trim();
    }

    fun GetPurse(): Long? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return Number(HypixelUtil.GetSidebar(), Regex("^(?:Purse|Piggy): ([\\d,]+)"));
    }

    private fun Number(Lines: List<String>, Pattern: Regex): Long? {
        return HypixelUtil.Find(Lines, Pattern)?.replace(",", "")?.toLongOrNull();
    }
}