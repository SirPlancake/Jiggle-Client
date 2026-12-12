package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;

object Dungeon {
    private val FLOOR: Regex = Regex("The Catacombs \\(([FM]\\d|E)\\)");
    private val AREA: Regex = Regex("^Dungeon: (.+)$");

    fun IsDungeon(): Boolean {
        if (!HypixelUtil.IsSkyBlock()) return false;
        return GetFloor() != null || HypixelUtil.Find(HypixelUtil.GetTabList(), AREA) != null;
    }

    fun GetFloor(): String? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return HypixelUtil.Find(HypixelUtil.GetSidebar(), FLOOR);
    }
}
