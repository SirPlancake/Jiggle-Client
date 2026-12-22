package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import kotlin.math.floor;

object Dungeon {
    private const val CELL: Int = 32;
    private const val CELL_OFFSET: Double = 8.5;
    private const val CELL_SHIFT: Int = 8;
    private const val GRID_START: Double = -200.0;
    private const val GRID_END: Double = -8.0;
    private val FLOOR: Regex = Regex("The Catacombs \\(([FM]\\d|E)\\)");
    private val AREA: Regex = Regex("^Dungeon: (.+)$");

    fun IsDungeon(): Boolean {
        if (!HypixelUtil.IsSkyBlock()) return false;
        return GetFloor() != null || HypixelUtil.Find(HypixelUtil.GetTabList(), AREA) != null;
    }

    fun IsClearing(): Boolean {
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return false;
        return IsDungeon() && !DungeonScore.InBoss && OnGrid(Player.x) && OnGrid(Player.z);
    }

    fun IsOffGrid(): Boolean {
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return false;
        return !OnGrid(Player.x) || !OnGrid(Player.z);
    }

    private fun OnGrid(Coordinate: Double): Boolean {
        return Coordinate >= GRID_START && Coordinate < GRID_END;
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
