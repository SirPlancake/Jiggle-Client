package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.TitleUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonParty;
import dev.sirplancake.client.util.hypixel.ServerClock;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.util.ARGB;
import java.util.EnumMap;

object DragonsModule : Module {
    private const val FLOOR: String = "M7";
    private const val SPAWN_TICKS: Long = 100L;
    private const val QUIET_TICKS: Long = 40L;
    private const val PAIR_TICKS: Long = 5L;
    private const val TICKS_PER_SECOND: Double = 20.0;
    private const val SIGN_COUNT: Int = 20;
    private const val SIGN_Y: Double = 19.0;
    private const val SIGN_WIDTH: Float = 2.0f;
    private const val SIGN_HEIGHT: Float = 3.0f;
    private const val TEXT_HEIGHT: Double = 6.0;
    private const val TEXT_SCALE: Float = 0.25f;

    override val ID: String = "m7_dragons";
    override val Name: String = "M7 Dragons";
    override val Description: String = "Shows which dragon spawns next and when, and which one is yours. Berserk, Mage and Healer take one side, Archer and Tank the other.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.2.0";
    override val Floors: String = "M7";
    override var Enabled: Boolean = false;
    private val ShowTime: BooleanSetting = BooleanSetting("time", true);
    private val ShowBox: BooleanSetting = BooleanSetting("box", true);
    private val ShowTitle: BooleanSetting = BooleanSetting("title", true);
    private val ShowTracer: BooleanSetting = BooleanSetting("tracer", true);
    override val Stored: List<Setting<*>> = listOf(ShowTime, ShowBox, ShowTitle, ShowTracer);

    private val Spawns: MutableMap<WitherDragon, Long> = EnumMap(WitherDragon::class.java);
    private var Mine: WitherDragon? = null;
    private var ChosenUntil: Long = 0L;
    private var LastLevel: ClientLevel? = null;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Spawns" to listOf(
            SettingRows.Toggle("Spawn Timer", ShowTime),
            SettingRows.Toggle("Spawn Boxes", ShowBox)
        ), "My Dragon" to listOf(
            SettingRows.Toggle("Title", ShowTitle),
            SettingRows.Toggle("Tracer", ShowTracer)
        ));
    }

    @JvmStatic
    fun OnParticles(Packet: ClientboundLevelParticlesPacket) {
        if (!Enabled || !IsSign(Packet) || Dungeon.GetFloor() != FLOOR) return;
        val Dragon: WitherDragon = WitherDragon.At(Packet.x, Packet.z) ?: return;
        val Now: Long = ServerClock.Now;
        if (Now < (Spawns[Dragon] ?: Long.MIN_VALUE) + QUIET_TICKS) return;
        Spawns[Dragon] = Now + SPAWN_TICKS;
    }

    private fun IsSign(Packet: ClientboundLevelParticlesPacket): Boolean {
        return Packet.particle.type == ParticleTypes.FLAME && Packet.count == SIGN_COUNT && Packet.y == SIGN_Y && Packet.xDist == SIGN_WIDTH && Packet.yDist == SIGN_HEIGHT && Packet.zDist == SIGN_WIDTH;
    }

    private fun Tick(Game: Minecraft) {
        if (!Enabled || Game.level !== LastLevel) {
            LastLevel = Game.level;
            Spawns.clear();
            ChosenUntil = 0L;
        }
        if (ServerClock.Now >= ChosenUntil) Mine = null;
        if (Mine == null) Choose(Game, ServerClock.Now);
    }

    private fun Choose(Game: Minecraft, Now: Long) {
        val Waiting: Map<WitherDragon, Long> = Spawns.filterValues {
            Time: Long -> Time > maxOf(Now, ChosenUntil + PAIR_TICKS);
        };
        val Earliest: Long = Waiting.values.minOrNull() ?: return;
        if (Waiting.size == 1 && Earliest - Now > SPAWN_TICKS - PAIR_TICKS) return;
        val Dragon: WitherDragon = WitherDragon.First(Waiting.keys, Game.player?.let(DungeonParty::ClassOf)) ?: return;
        Mine = Dragon;
        ChosenUntil = Waiting.getValue(Dragon);
        if (ShowTitle.Value) TitleUtil.Show(Component.literal("Dragon Spawning").withColor(ARGB.transparent(Dragon.Color)), TitleUtil.Line("Go to ", Dragon.Label, Color = Dragon.Shade));
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled) return;
        val Now: Long = ServerClock.Now;
        for ((Dragon: WitherDragon, Time: Long) in Spawns) if (Time > Now) Draw(Context, Dragon, Time - Now);
    }

    private fun Draw(Context: WorldContext, Dragon: WitherDragon, Left: Long) {
        if (ShowBox.Value) WorldRenderUtil.EntityBox(Context, Dragon.Area, Dragon.Color, false, false);
        if (ShowTime.Value) WorldRenderUtil.Text(Context, Dragon.Spawn.add(0.0, TEXT_HEIGHT, 0.0), Dragon.Label + " " + NumberUtil.Decimal(Left / TICKS_PER_SECOND, 1) + "s", Dragon.Color, TEXT_SCALE);
        if (ShowTracer.Value && Dragon == Mine) WorldRenderUtil.PointTracer(Context, Dragon.Spawn, Dragon.Color, false);
    }
}
