package dev.sirplancake.client.module.fishing.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.ChatTarget;
import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import java.util.UUID;

object FishingMessagesModule : Module {
    private const val LEVEL_TAG: String = "[Lv";
    private const val SCAN_TICKS: Int = 2;
    private const val OWN_WINDOW_MILLIS: Long = 3000;
    private const val MIN_RANGE: Int = 4;
    private const val MAX_RANGE: Int = 129;
    private const val INFINITY: String = "∞";
    private const val BODY_REACH: Double = 1.5;
    private const val BODY_DEPTH: Double = 4.0;
    private const val REAL_PLAYER_VERSION: Int = 4;
    private val CODES: Regex = Regex("§.");

    override val ID: String = "fishing_messages";
    override val Name: String = "Fishing Messages";
    override val Description: String = "Announces when you or someone near you fishes up a rare sea creature.";
    override val Category: Int = Module.FISHING;
    override val Tab: String = "Other";
    override var Enabled: Boolean = false;

    private val SEA: List<SeaCreature> = listOf(
        Creature("Great White Shark", "GWS", "great_white_shark", "a Great White Shark has tracked your scent"),
        Creature("Sea Emperor", "Emperor", "sea_emperor", "Emperor arises from the depths", "Sea Emperor", "Loch Emperor"),
        Creature("Wiki Tiki", "Wiki Tiki", "wiki_tiki", "you have disturbed the Wiki Tiki"),
        Creature("Titanoboa", "Titanoboa", "titanoboa", "A massive Titanoboa surfaces"),
        Creature("Water Hydra", "Hydra", "water_hydra", "The Water Hydra has come to test your strength"),
        Creature("Abyssal Miner", "Abyssal Miner", "abyssal_miner", "An Abyssal Miner breaks out of the water"),
        Creature("Phantom Fisher", "Phantom Fisher", "phantom_fisher", "Phantom Fisher has come to haunt you"),
        Creature("Grim Reaper", "Reaper", "grim_reaper", "manifestation of death himself"),
        Creature("Yeti", "Yeti", "yeti", "What is this creature!?"),
        Creature("Reindrake", "Reindrake", "reindrake", "A Reindrake forms from the depths")
    );
    private val LAVA: List<SeaCreature> = listOf(
        Creature("Thunder", "Thunder", "thunder", "as Thunder emerges"),
        Creature("Lord Jawbus", "Jawbus", "lord_jawbus", "Lord Jawbus has arrived"),
        Creature("Plhlegblast", "Plhlegblast", "plhlegblast", "A Plhlegblast appeared"),
        Creature("Ragnarok", "Ragnarok", "ragnarok", "Ragnarok is here")
    );
    private val CREATURES: List<SeaCreature> = SEA + LAVA;
    private val Nearby: BooleanSetting = BooleanSetting("nearby", true);
    private val Range: IntSetting = IntSetting("range", 48);
    private val SendTo: StringSetting = ChatTarget.Setting();
    private val Glow: BooleanSetting = BooleanSetting("glow", true);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val HighlightColor: IntSetting = IntSetting("highlight_color", 0x3300C8FF);
    override val Stored: List<Setting<*>> = CREATURES.map(SeaCreature::Option) + listOf(Nearby, Range, SendTo, Glow, Tracer, HighlightColor);

    private val Bodies: MutableMap<UUID, LivingEntity> = mutableMapOf();

    private val Seen: MutableSet<UUID> = mutableSetOf();
    private val Pending: MutableMap<UUID, Pair<SeaCreature, Long>> = mutableMapOf();
    private val OwnAt: MutableMap<SeaCreature, Long> = mutableMapOf();
    private var LastLevel: ClientLevel? = null;
    private var Ticks: Int = 0;

    private fun Creature(Name: String, Short: String, Key: String, Catch: String, vararg Tags: String): SeaCreature {
        val Names: List<String> = if (Tags.isEmpty()) listOf(Name) else Tags.toList();
        return SeaCreature(Name, Short, Names, Catch, BooleanSetting(Key, true));
    }

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: LevelRenderContext -> Render(Context);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf(
            "Sea Creatures" to CREATURES.map(::Switch),
            "Options" to listOf(
                Switch("Nearby Catches", Nearby),
                Filling("Within (blocks)", SliderWidget(MIN_RANGE, MAX_RANGE, Range.Value.coerceIn(MIN_RANGE, MAX_RANGE), ::RangeLabel) {
                    Value: Int -> Range.Value = Value;
                }, SliderWidget.HEIGHT),
                ChatTarget.Row(SendTo),
                Switch("Glow", Glow),
                Switch("Tracer", Tracer),
                Fixed("Color", ColorWidget(HighlightColor.Value) {
                    Value: Int -> HighlightColor.Value = Value;
                }, ColorWidget.WIDTH, ColorWidget.HEIGHT)
            )
        );
    }

    private fun RangeLabel(Value: Int): String {
        return if (Value >= MAX_RANGE) INFINITY else Value.toString();
    }

    private fun InRange(Target: Entity, Player: LocalPlayer): Boolean {
        return Range.Value >= MAX_RANGE || Target.distanceToSqr(Player) <= (Range.Value * Range.Value).toDouble();
    }

    private fun Switch(Entry: SeaCreature): SettingRow {
        return Switch(Entry.Name, Entry.Option);
    }

    private fun Switch(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }

    private fun Hear(Text: String) {
        if (!Enabled) return;
        val Entry: SeaCreature = CREATURES.firstOrNull {
            Candidate: SeaCreature -> Candidate.Caught(Text);
        } ?: return;
        OwnAt[Entry] = System.currentTimeMillis();
        Settle();
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Player: LocalPlayer? = Game.player;
        if (Level !== LastLevel) {
            LastLevel = Level;
            Seen.clear();
            Pending.clear();
            ClearBodies();
        }
        if (!Enabled || Level == null || Player == null) {
            ClearBodies();
            return;
        }
        if (Ticks++ % SCAN_TICKS != 0) return;
        Scan(Level, Player);
        Settle();
    }

    private fun Scan(Level: ClientLevel, Player: LocalPlayer) {
        val Found: MutableMap<UUID, LivingEntity> = mutableMapOf();
        for (Target: Entity in Level.entitiesForRendering()) {
            if (!InRange(Target, Player)) continue;
            val Entry: SeaCreature = CreatureOf(Target) ?: continue;
            if (!Entry.Option.Value) continue;
            BodyOf(Level, Target, Player)?.let {
                Body: LivingEntity -> Found[Target.uuid] = Body;
            };
            if (!Seen.add(Target.uuid)) continue;
            Pending[Target.uuid] = Pair(Entry, System.currentTimeMillis());
        }
        UpdateBodies(Found);
    }

    private fun BodyOf(Level: ClientLevel, Tag: Entity, Player: LocalPlayer): LivingEntity? {
        val Area: AABB = AABB(Tag.x - BODY_REACH, Tag.y - BODY_DEPTH, Tag.z - BODY_REACH, Tag.x + BODY_REACH, Tag.y, Tag.z + BODY_REACH);
        return Level.getEntitiesOfClass(LivingEntity::class.java, Area) {
            Candidate: LivingEntity -> IsBody(Candidate, Player);
        }.minWithOrNull(compareBy<LivingEntity> {
            Candidate: LivingEntity -> Candidate is Player;
        }.thenBy {
            Candidate: LivingEntity -> Candidate.distanceToSqr(Tag);
        });
    }

    private fun IsBody(Candidate: LivingEntity, Player: LocalPlayer): Boolean {
        if (Candidate is ArmorStand || Candidate === Player || !Candidate.isAlive || Candidate.isInvisible) return false;
        return Candidate !is Player || Candidate.uuid.version() != REAL_PLAYER_VERSION;
    }

    private fun UpdateBodies(Found: Map<UUID, LivingEntity>) {
        Bodies.values.filter {
            Body: LivingEntity -> Body !in Found.values;
        }.forEach(EntityHighlightUtil::Remove);
        Bodies.clear();
        Bodies.putAll(Found);
        Bodies.values.forEach {
            Body: LivingEntity -> if (Glow.Value) EntityHighlightUtil.Set(Body, HighlightColor.Value) else EntityHighlightUtil.Remove(Body);
        };
    }

    private fun ClearBodies() {
        Bodies.values.forEach(EntityHighlightUtil::Remove);
        Bodies.clear();
    }

    private fun Render(Context: LevelRenderContext) {
        if (!Enabled || !Tracer.Value) return;
        Bodies.values.filter(LivingEntity::isAlive).forEach {
            Body: LivingEntity -> WorldRenderUtil.Tracer(Context, Body, HighlightColor.Value);
        };
    }

    private fun CreatureOf(Target: Entity): SeaCreature? {
        val Label: String = Target.customName?.string?.replace(CODES, "") ?: return null;
        if (!Label.contains(LEVEL_TAG)) return null;
        return CREATURES.firstOrNull {
            Entry: SeaCreature -> Entry.Matches(Label);
        };
    }

    private fun Settle() {
        val Now: Long = System.currentTimeMillis();
        for (Key: UUID in Pending.keys.toList()) {
            val Entry: Pair<SeaCreature, Long> = Pending[Key] ?: continue;
            val Own: Boolean = Math.abs(Entry.second - (OwnAt[Entry.first] ?: 0)) <= OWN_WINDOW_MILLIS;
            if (!Nearby.Value && !Own && Now - Entry.second <= OWN_WINDOW_MILLIS) continue;
            Pending.remove(Key);
            if ((Nearby.Value || Own) && Entry.first.Option.Value) Send(Entry.first.Short + " has spawned!");
        }
    }

    private fun Send(Text: String) {
        ChatTarget.Send(SendTo, Text);
    }
}
