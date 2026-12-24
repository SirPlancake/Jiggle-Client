package dev.sirplancake.client.util.hypixel;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import java.lang.ref.WeakReference;

object DeadMobs {
    private const val DEATH_EVENT: Byte = 3;
    private val Seen: MutableSet<Int> = mutableSetOf();
    private var LastLevel: WeakReference<ClientLevel?> = WeakReference(null);

    fun OnEntityEvent(Target: LivingEntity, Event: Byte) {
        if (Event != DEATH_EVENT) return;
        CheckLevel();
        Seen.add(Target.id);
    }

    fun IsDead(Target: LivingEntity): Boolean {
        CheckLevel();
        return Target.isRemoved || Target.isDeadOrDying || Target.id in Seen || ShadowAssassins.IsDead(Target);
    }

    private fun CheckLevel() {
        val Level: ClientLevel? = Minecraft.getInstance().level;
        if (Level === LastLevel.get()) return;
        LastLevel = WeakReference(Level);
        Seen.clear();
    }
}
