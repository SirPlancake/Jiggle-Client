package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;
import kotlin.math.floor;

object Dungeon {
    private const val CELL: Int = 32;
    private const val CELL_OFFSET: Double = 8.5;
    private const val CELL_SHIFT: Int = 8;
    private val FLOOR: Regex = Regex("The Catacombs \\(([FM]\\d|E)\\)");
    private val AREA: Regex = Regex("^Dungeon: (.+)$");

    fun IsDungeon(): Boolean {
        if (!HypixelUtil.IsSkyBlock()) return false;
        return GetFloor() != null || HypixelUtil.Find(HypixelUtil.GetTabList(), AREA) != null;
    }

    fun RoomCorner(Coordinate: Double): Int {
        val Shifted: Int = floor(Coordinate + CELL_OFFSET).toInt();
        return Shifted - Math.floorMod(Shifted, CELL) - CELL_SHIFT;
    }

    fun GetScore(): Int {
        return DungeonScore.Score();
    }

    fun GetCrypts(): Int {
        return DungeonScore.Crypts();
    }

    fun IsMimicDead(): Boolean {
        return DungeonScore.MimicDead;
    }

    fun IsPrinceDead(): Boolean {
        return DungeonScore.PrinceDead;
    }

    fun GetFloor(): String? {
        if (!HypixelUtil.IsSkyBlock()) return null;
        return HypixelUtil.Find(HypixelUtil.GetSidebar(), FLOOR);
    }
}
