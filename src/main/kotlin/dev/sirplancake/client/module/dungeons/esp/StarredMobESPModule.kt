package dev.sirplancake.client.module.dungeons.esp;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.dungeons.misc.SpiritBears;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.util.hypixel.DeadMobs;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonParty;
import dev.sirplancake.client.util.hypixel.map.CurrentRoom;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

object StarredMobESPModule : Module {
    private const val STAR: String = "✯";
    private const val HEART: String = "❤";
    private const val SEARCH_RADIUS: Double = 0.75;
    private const val SEARCH_DEPTH: Double = 3.0;
    private const val SEARCH_HEIGHT: Double = 0.5;
    private val CODES: Regex = Regex("§.");
    private val NO_HEALTH: Regex = Regex("(?<![\\d.,])0(?:/[\\d.,]+[kKmMbB]?)?❤");
    private val MINIBOSSES: Set<String> = setOf("Lost Adventurer", "Frozen Adventurer", "Diamond Guy", "King Midas", "Shadow Assassin");

    override val ID: String = "starred_mob_esp";
    override val Name: String = "Starred Mob ESP";
    override val Description: String = "Highlights starred mobs and minibosses in your dungeon room. Minibosses are left out in the F4 and M4 boss fight.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val Marks: ESPMarks = ESPMarks();
    private val RoomOnly: BooleanSetting = BooleanSetting("room_only", true);
    private val Minibosses: BooleanSetting = BooleanSetting("minibosses", true);
    private val Tracers: BooleanSetting = BooleanSetting("tracers", false);
    private val StarColor: IntSetting = IntSetting("star_color", 0x55FDFF00);
    private val MinibossColor: IntSetting = IntSetting("miniboss_color", 0x555A00FF);
    override val Stored: List<Setting<*>> = Marks.Stored + listOf(RoomOnly, Minibosses, Tracers, StarColor, MinibossColor);

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Marks.Show(Find(Game));
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Marks.Draw(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to Marks.Rows() + ESPMarks.Toggle("Tracers", Tracers), "Mobs" to listOf(
            ESPMarks.Toggle("My Room Only", RoomOnly),
            ESPMarks.Toggle("Minibosses", Minibosses),
            ESPMarks.Color("Starred Color", StarColor),
            ESPMarks.Color("Miniboss Color", MinibossColor)
        ));
    }

    private fun Find(Game: Minecraft): List<ESPMarks.Mark> {
        val Level: ClientLevel = Game.level ?: return listOf();
        val Self: LocalPlayer = Game.player ?: return listOf();
        if (!Enabled || !Dungeon.IsDungeon()) return listOf();
        val SkipMinibosses: Boolean = SpiritBears.InFight();
        val Found: MutableSet<LivingEntity> = linkedSetOf();
        for (Each: Entity in Level.entitiesForRendering()) {
            val Mob: LivingEntity = Starred(Level, Self, Each) ?: continue;
            if (SkipMinibosses && HasMinibossName(Mob)) continue;
            if (Marks.InReach(Self, Mob) && (!RoomOnly.Value || CurrentRoom.Shares(Level, Self, Mob)) && Marks.Visible(Mob)) Found.add(Mob);
        }
        return Found.map {
            Mob: LivingEntity -> ESPMarks.Mark(Mob, if (IsMiniboss(Mob)) MinibossColor.Value else StarColor.Value, Tracers.Value);
        };
    }

    private fun Starred(Level: ClientLevel, Self: LocalPlayer, Each: Entity): LivingEntity? {
        if (Each is Player) return if (Each !== Self && IsMiniboss(Each) && !DeadMobs.IsDead(Each)) Each else null;
        val Tag: String = TagOf(Each) ?: return null;
        if (Each !is ArmorStand || !Tag.contains(STAR) || NO_HEALTH.containsMatchIn(Tag)) return null;
        return MobBelow(Level, Each);
    }

    private fun MobBelow(Level: ClientLevel, Stand: ArmorStand): LivingEntity? {
        val Area: AABB = AABB(Stand.x - SEARCH_RADIUS, Stand.y - SEARCH_DEPTH, Stand.z - SEARCH_RADIUS, Stand.x + SEARCH_RADIUS, Stand.y + SEARCH_HEIGHT, Stand.z + SEARCH_RADIUS);
        val Nearby: List<LivingEntity> = Level.getEntities(Stand, Area, ::IsMob).filterIsInstance<LivingEntity>();
        val Paired: Entity? = Level.getEntity(Stand.id - 1);
        if (Paired is LivingEntity && Paired !is ArmorStand && Paired.boundingBox.intersects(Area)) return if (IsMob(Paired)) Paired else null;
        return Nearby.filterNot {
            Mob: LivingEntity -> HasOwnTag(Level, Mob, Stand);
        }.minByOrNull {
            Mob: LivingEntity -> Mob.distanceToSqr(Stand.x, Mob.y, Stand.z) + (Stand.y - Mob.boundingBox.maxY) * (Stand.y - Mob.boundingBox.maxY);
        };
    }

    private fun HasOwnTag(Level: ClientLevel, Mob: LivingEntity, Stand: ArmorStand): Boolean {
        val Next: Entity = Level.getEntity(Mob.id + 1) ?: return false;
        return Next !== Stand && TagOf(Next)?.contains(HEART) == true;
    }

    private fun TagOf(Each: Entity): String? {
        return if (Each is ArmorStand) Each.customName?.string?.replace(CODES, "") else null;
    }

    private fun IsMob(Target: Entity): Boolean {
        return Target is LivingEntity && Target !is ArmorStand && !DeadMobs.IsDead(Target) && Target !is LocalPlayer && !DungeonParty.IsPerson(Target);
    }

    private fun IsMiniboss(Mob: LivingEntity): Boolean {
        return Minibosses.Value && HasMinibossName(Mob);
    }

    private fun HasMinibossName(Mob: LivingEntity): Boolean {
        return Mob is Player && Mob.name.string in MINIBOSSES && !DungeonParty.IsPerson(Mob);
    }
}
