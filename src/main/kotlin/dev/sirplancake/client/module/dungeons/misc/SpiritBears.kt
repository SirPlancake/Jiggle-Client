package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.module.dungeons.message.BearMessageModule;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.CountdownTitle;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Ghast;

object SpiritBears {
    private const val FLOOR: Char = '4';
    private const val SPAWNED: String = "A Spirit Bear has appeared!";
    private const val KILLED: String = "The Spirit Bow has dropped!";
    private const val CROWD_Y: Double = 76.0;
    private const val DEATH_EVENT: Byte = 3;
    private const val SCAN_TICKS: Int = 5;
    private val CODES: Regex = Regex("§.");

    val Title: CountdownTitle = CountdownTitle("Bear Spawning");
    private val Kills: MutableSet<Int> = mutableSetOf();
    private var Lights: SpiritLights = SpiritLights();
    private var BearOut: Boolean = false;
    private var Called: Boolean = false;
    private var Active: Boolean = false;
    private var Ticks: Int = 0;

    fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (Active && !Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
    }

    fun InFight(): Boolean {
        return DungeonScore.InBoss && Dungeon.GetFloor()?.last() == FLOOR;
    }

    fun OnEntityEvent(Target: LivingEntity, Event: Byte) {
        if (Active && Event == DEATH_EVENT) Count(Target);
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        Active = Level != null && (BearMessageModule.Enabled || SpiritESPModule.WantsTitle()) && InFight();
        if (Level == null || !Active) {
            Kills.clear();
            Lights = SpiritLights();
            BearOut = false;
            Called = false;
            Title.Stop();
            return;
        }
        Level.entitiesForRendering().filterIsInstance<Mob>().filter(Mob::isDeadOrDying).forEach(::Count);
        val Filled: Boolean = Ticks++ % SCAN_TICKS == 0 && Lights.JustFilled(Level);
        if (Filled || Kills.size >= BearMessageModule.MobsNeeded()) Call();
        if (SpiritESPModule.WantsTitle()) Title.Tick(Game, SpiritESPModule.BearShade()) else Title.Stop();
    }

    private fun Count(Target: LivingEntity) {
        if (!BearOut && Target is Mob && Target !is Ghast && Target.y < CROWD_Y) Kills.add(Target.id);
    }

    private fun Call() {
        if (BearOut || Called) return;
        Called = true;
        JiggleClient.LOGGER.info("Spirit Bear soon: {} kills counted, {}", Kills.size, Lights.Summary());
        BearMessageModule.OnSoon();
        SpiritESPModule.OnSoon();
    }

    private fun Hear(Text: String) {
        if (Text == SPAWNED) {
            JiggleClient.LOGGER.info("Spirit Bear spawned: {} kills counted, {}", Kills.size, Lights.Summary());
            Lights.OnBearSpawned();
            BearOut = true;
            Title.Stop();
        }
        if (Text != KILLED) return;
        Kills.clear();
        BearOut = false;
        Called = false;
    }
}
