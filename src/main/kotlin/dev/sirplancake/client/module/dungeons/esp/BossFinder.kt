package dev.sirplancake.client.module.dungeons.esp;

import dev.sirplancake.client.util.hypixel.DungeonParty;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

class BossFinder {
    companion object {
        private const val TAG_REACH: Double = 2.0;
        private const val TAG_SPREAD: Double = 0.5;
        private const val SEARCH_SPREAD: Double = 16.0;
        private const val THORN_FLOOR: Char = '4';
        private const val WITHER_FLOOR: Char = '7';
        private const val RUN_OVER: String = "☠ Defeated";
        private val CODES: Regex = Regex("§.");
        private val BOSSES: Set<String> = setOf("Bonzo", "Scarf", "The Professor", "Thorn", "Sadan", "Maxor", "Storm", "Goldor", "Necron");
        private val FLOORS: Map<Char, Set<String>> = mapOf('1' to setOf("Bonzo"), '2' to setOf("Scarf"), '3' to setOf("The Professor"), '4' to setOf("Thorn"), '6' to setOf("Sadan"), '7' to setOf("Maxor", "Storm", "Goldor", "Necron"));
        private val WITHERS: List<String> = listOf("Maxor", "Storm", "Goldor", "Necron");
        private val TAG: Regex = Regex("(?<![\\w'])(" + BOSSES.joinToString("|") + ")(?![\\w'])");
        private val SPEECH: Regex = Regex("^\\[BOSS] (" + BOSSES.joinToString("|") + "):");
    }

    private val Named: MutableMap<Int, String> = mutableMapOf();
    private val Defeated: MutableSet<String> = mutableSetOf();
    private var Over: Boolean = false;
    private var Floor: Char? = null;

    fun Hear(Text: String) {
        val Plain: String = Text.replace(CODES, "");
        if (Plain.contains(RUN_OVER)) Over = true;
        val Speaker: String = SPEECH.find(Plain)?.groupValues?.get(1) ?: return;
        Defeated.addAll(WITHERS.take(maxOf(0, WITHERS.indexOf(Speaker))));
    }

    fun ReadTags(Level: ClientLevel, Current: Char?) {
        Floor = Current;
        for (Each: Entity in Level.entitiesForRendering()) {
            if (Each !is ArmorStand) continue;
            val Name: String = TAG.find(Each.name.string.replace(CODES, ""))?.groupValues?.get(1) ?: continue;
            if (Name !in Expected()) continue;
            val Owner: Entity = OwnerOf(Level, Each) ?: continue;
            Named.values.removeIf {
                Other: String -> Other == Name;
            };
            Named[Owner.id] = Name;
        }
    }

    fun IsBoss(Mob: LivingEntity): Boolean {
        if (Over || !CanBeBoss(Mob)) return false;
        if (Mob is Player && Mob.name.string in Expected()) Named[Mob.id] = Mob.name.string;
        val Name: String = Named[Mob.id] ?: return Mob is WitherBoss;
        return Name !in Defeated;
    }

    private fun OwnerOf(Level: ClientLevel, Stand: ArmorStand): Entity? {
        val Spot: Vec3 = Stand.position();
        return Level.getEntities(Stand, Stand.boundingBox.inflate(SEARCH_SPREAD, TAG_REACH * 2, SEARCH_SPREAD)) {
            Mob: Entity -> CanBeBoss(Mob) && Mob.boundingBox.inflate(TAG_SPREAD, TAG_REACH, TAG_SPREAD).contains(Spot);
        }.minByOrNull {
            Mob: Entity -> Mob.distanceToSqr(Spot.x, Mob.y, Spot.z);
        };
    }

    private fun Expected(): Set<String> {
        return FLOORS[Floor] ?: setOf();
    }

    private fun CanBeBoss(Mob: Entity): Boolean {
        if (Floor == THORN_FLOOR && Mob !is Ghast) return false;
        if (Floor == WITHER_FLOOR && Mob !is WitherBoss) return false;
        return Mob is LivingEntity && Mob !is ArmorStand && !Mob.isInvisible && !Mob.isDeadOrDying && !DungeonParty.IsPerson(Mob);
    }
}
