package dev.sirplancake.client.module.dungeons.esp;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.dungeons.misc.SpiritBears;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonParty;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import dev.sirplancake.client.util.hypixel.map.CurrentRoom;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.player.Player;

object EntityESPModule : Module {
    override val ID: String = "entity_esp";
    override val Name: String = "Entity ESP";
    override val Description: String = "Highlights floor bosses, secret bats and teammates in dungeons. Bats are left out in the F4 and M4 boss fight.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override var Enabled: Boolean = false;
    private val Marks: ESPMarks = ESPMarks();
    private val Bosses: BooleanSetting = BooleanSetting("bosses", true);
    private val Bats: BooleanSetting = BooleanSetting("bats", true);
    private val Teammates: BooleanSetting = BooleanSetting("teammates", true);
    private val BossTracers: BooleanSetting = BooleanSetting("boss_tracers", true);
    private val BatTracers: BooleanSetting = BooleanSetting("bat_tracers", true);
    private val BossColor: IntSetting = IntSetting("boss_color", 0x55EF4444);
    private val BatColor: IntSetting = IntSetting("bat_color", 0x55EC4899);
    private val ArcherColor: IntSetting = IntSetting("archer_color", 0x55F97316);
    private val BerserkColor: IntSetting = IntSetting("berserker_color", 0x55FFFFFF);
    private val HealerColor: IntSetting = IntSetting("healer_color", 0x55EC4899);
    private val MageColor: IntSetting = IntSetting("mage_color", 0x5538BDF8);
    private val TankColor: IntSetting = IntSetting("tank_color", 0x5522C55E);
    override val Stored: List<Setting<*>> = Marks.Stored + listOf(Bosses, Bats, Teammates, BossTracers, BatTracers, BossColor, BatColor, ArcherColor, BerserkColor, HealerColor, MageColor, TankColor);
    private val ClassColors: Map<String, IntSetting> = mapOf("Archer" to ArcherColor, "Berserk" to BerserkColor, "Healer" to HealerColor, "Mage" to MageColor, "Tank" to TankColor);
    private var Finder: BossFinder = BossFinder();
    private var LastLevel: ClientLevel? = null;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Marks.Show(Find(Game));
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Finder.Hear(Message.string);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Marks.Draw(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to Marks.Rows() + listOf(
            ESPMarks.Toggle("Bosses", Bosses),
            ESPMarks.Toggle("Boss Tracers", BossTracers),
            ESPMarks.Toggle("Bats", Bats),
            ESPMarks.Toggle("Bat Tracers", BatTracers),
            ESPMarks.Toggle("Teammates", Teammates)
        ), "Colors" to listOf(
            ESPMarks.Color("Bosses", BossColor),
            ESPMarks.Color("Bats", BatColor),
            ESPMarks.Color("Archer", ArcherColor),
            ESPMarks.Color("Berserk", BerserkColor),
            ESPMarks.Color("Healer", HealerColor),
            ESPMarks.Color("Mage", MageColor),
            ESPMarks.Color("Tank", TankColor)
        ));
    }

    private fun Find(Game: Minecraft): List<ESPMarks.Mark> {
        val Level: ClientLevel? = Game.level;
        if (Level !== LastLevel) {
            LastLevel = Level;
            Finder = BossFinder();
        }
        val Self: LocalPlayer = Game.player ?: return listOf();
        if (!Enabled || Level == null || !Dungeon.IsDungeon()) return listOf();
        val ShowBosses: Boolean = Bosses.Value && DungeonScore.InBoss;
        if (ShowBosses) Finder.ReadTags(Level, Dungeon.GetFloor()?.last());
        val ShowBats: Boolean = Bats.Value && !SpiritBears.InFight();
        return Level.entitiesForRendering().filterIsInstance<LivingEntity>().mapNotNull {
            Mob: LivingEntity -> if (Mob === Self || !Marks.InReach(Self, Mob)) null else MarkFor(Level, Self, Mob, ShowBats, ShowBosses);
        };
    }

    private fun MarkFor(Level: ClientLevel, Self: LocalPlayer, Mob: LivingEntity, ShowBats: Boolean, ShowBosses: Boolean): ESPMarks.Mark? {
        if (Mob is Bat) return if (ShowBats && IsSecretBat(Mob) && CurrentRoom.Shares(Level, Self, Mob)) ESPMarks.Mark(Mob, BatColor.Value, BatTracers.Value) else null;
        if (ShowBosses && Finder.IsBoss(Mob)) return if (Marks.Visible(Mob)) ESPMarks.Mark(Mob, BossColor.Value, BossTracers.Value) else null;
        if (!Teammates.Value || Mob !is Player) return null;
        val Shade: IntSetting = ClassColors[DungeonParty.ClassOf(Mob)] ?: return null;
        return if (Marks.Visible(Mob)) ESPMarks.Mark(Mob, Shade.Value, false) else null;
    }

    private fun IsSecretBat(Mob: Bat): Boolean {
        return !Mob.isInvisible && !Mob.isPassenger && !Mob.isVehicle;
    }
}
