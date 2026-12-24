package dev.sirplancake.client.util.hypixel.map;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import java.lang.ref.WeakReference;
import kotlin.math.roundToInt;

object CurrentRoom {
    const val OUTSIDE: Int = -1;
    private val Known: MutableMap<Int, RoomInfo> = mutableMapOf();
    private var LastLevel: WeakReference<ClientLevel?> = WeakReference(null);

    fun Shares(Level: ClientLevel, Self: Entity, Target: Entity): Boolean {
        val Here: Int = CellOf(Self);
        val There: Int = CellOf(Target);
        if (Here == There) return true;
        if (Here == OUTSIDE || There == OUTSIDE) return false;
        val Room: RoomInfo = InfoAt(Level, Here) ?: return false;
        return Room === InfoAt(Level, There);
    }

    fun CellOf(Target: Entity): Int {
        val Column: Int = DungeonMap.ToCell(Target.x).roundToInt();
        val Row: Int = DungeonMap.ToCell(Target.z).roundToInt();
        if (Column !in 0 until DungeonMap.SIZE || Row !in 0 until DungeonMap.SIZE) return OUTSIDE;
        return Row * DungeonMap.SIZE + Column;
    }

    fun InfoAt(Level: ClientLevel, Cell: Int): RoomInfo? {
        if (Level !== LastLevel.get()) {
            Known.clear();
            LastLevel = WeakReference(Level);
        }
        val Found: RoomInfo = Known[Cell] ?: WorldScan.FindRoom(Level, Cell) ?: return null;
        Known[Cell] = Found;
        return Found;
    }
}
