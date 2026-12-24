package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.hypixel.map.CurrentRoom;
import dev.sirplancake.client.util.hypixel.map.DungeonMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import java.lang.ref.WeakReference;

object ShadowAssassins {
    private const val NAME: String = "Shadow Assassin";
    private const val HIDDEN_MILLIS: Long = 1000L;
    private val Revealed: MutableSet<Int> = mutableSetOf();
    private val HiddenSince: MutableMap<Int, Long> = mutableMapOf();
    private var LastLevel: WeakReference<ClientLevel?> = WeakReference(null);

    fun IsDead(Target: LivingEntity): Boolean {
        if (Target.name.string != NAME) return false;
        val Level: ClientLevel? = Minecraft.getInstance().level;
        if (Level !== LastLevel.get()) {
            LastLevel = WeakReference(Level);
            Revealed.clear();
            HiddenSince.clear();
        }
        if (!Target.isInvisible) {
            Revealed.add(Target.id);
            HiddenSince.remove(Target.id);
            return false;
        }
        if (Target.hurtTime > 0) Revealed.add(Target.id);
        if (DungeonMap.IsCleared(CurrentRoom.CellOf(Target))) return true;
        if (Target.id !in Revealed) return false;
        val Now: Long = System.currentTimeMillis();
        return Now - HiddenSince.getOrPut(Target.id) {
            Now;
        } >= HIDDEN_MILLIS;
    }
}