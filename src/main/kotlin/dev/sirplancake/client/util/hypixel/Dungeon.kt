package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import java.lang.ref.WeakReference;
import kotlin.math.floor;

object Dungeon {
    private const val CELL: Int = 32;
    private const val CELL_OFFSET: Double = 8.5;
    private const val CELL_SHIFT: Int = 8;
    private const val GRID_START: Double = -200.0;
    private const val GRID_END: Double = -8.0;
    private const val TICK_MILLIS: Long = 50L;
    private val FLOOR: Regex = Regex("The Catacombs \\(([FM]\\d|E)\\)");
    private val AREA: Regex = Regex("^Dungeon: (.+)$");

    private var ReadLevel: WeakReference<ClientLevel?> = WeakReference(null);
    private var ReadAt: Long = 0L;
    private var Floor: String? = null;
    private var Inside: Boolean = false;

    fun IsDungeon(): Boolean {
        Read();
        return Inside;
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
        Read();
        return Floor;
    }

    private fun Read() {
        val Level: ClientLevel? = Minecraft.getInstance().level;
        val Now: Long = System.currentTimeMillis();
        if (Level === ReadLevel.get() && Now - ReadAt in 0 until TICK_MILLIS) return;
        ReadLevel = WeakReference(Level);
        ReadAt = Now;
        val OnSkyBlock: Boolean = HypixelUtil.IsSkyBlock();
        Floor = if (OnSkyBlock) HypixelUtil.Find(HypixelUtil.GetSidebar(), FLOOR) else null;
        Inside = Floor != null || (OnSkyBlock && HypixelUtil.Find(HypixelUtil.GetTabList(), AREA) != null);
    }
}
