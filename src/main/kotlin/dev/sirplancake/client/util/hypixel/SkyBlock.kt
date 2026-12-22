package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;

object SkyBlock {
    private val LEVEL: Regex = Regex("^SB Level: \\[(\\d+)]");
    private val ISLAND: Regex = Regex("^(?:Area|Dungeon): (.+)$");
    private val PURSE: Regex = Regex("^(?:Purse|Piggy): ([\\d,]+)");

    fun GetLevel(): Int? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return HypixelUtil.FindNumber(HypixelUtil.GetTabList(), LEVEL)?.toInt();
    }

    fun GetIsland(): String? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return HypixelUtil.Find(HypixelUtil.GetTabList(), ISLAND)?.trim();
    }

    fun GetPurse(): Long? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return HypixelUtil.FindNumber(HypixelUtil.GetSidebar(), PURSE);
    }
}
