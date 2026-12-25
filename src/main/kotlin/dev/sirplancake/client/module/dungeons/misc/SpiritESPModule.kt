package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.DeadMobs;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

object SpiritESPModule : Module {
    private const val BEAR: String = "Spirit Bear";
    private const val BOW: String = "Spirit Bow";
    private const val CROWD_Y: Double = 76.0;
    private const val REAL_PLAYER_VERSION: Int = 4;
    private const val HEART: String = "❤";
    private const val MIN_RADIUS: Int = 1;
    private const val MAX_RADIUS: Int = 15;
    private const val SPOT_INFLATE: Double = 0.002;
    private const val SPAWN_MILLIS: Long = 3500L;
    private val SPOT: AABB = AABB(BlockPos(27, 81, 18)).inflate(SPOT_INFLATE);
    private val MIDDLE: AABB = AABB(BlockPos(5, 68, 5)).inflate(SPOT_INFLATE);
    private val CODES: Regex = Regex("§.");

    override val ID: String = "spirit_esp";
    override val Name: String = "Spirit ESP";
    override val Description: String = "Highlights the Spirit Bear and Spirit Bow, counts down to the next bear and clears mobs off the bow in the F4 and M4 boss fight.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override val Floors: String = "F4/M4";
    override var Enabled: Boolean = false;
    private val ShowBear: BooleanSetting = BooleanSetting("bear", true);
    private val BearColor: IntSetting = IntSetting("middle_color", 0x558B4513);
    private val ShowBow: BooleanSetting = BooleanSetting("bow", true);
    private val BowColor: IntSetting = IntSetting("bow_color", 0x5555FFFF);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ShowSpot: BooleanSetting = BooleanSetting("spot", true);
    private val SpotColor: IntSetting = IntSetting("spot_color", 0x5500FF50);
    private val HideMobs: BooleanSetting = BooleanSetting("hide_mobs", true);
    private val HideRadius: IntSetting = IntSetting("hide_radius", 5);
    private val SpawnTitle: BooleanSetting = BooleanSetting("spawn_title", true);
    private val SpawnDing: BooleanSetting = BooleanSetting("spawn_ding", true);
    private val AutoPull: BooleanSetting = BooleanSetting("auto_pull", false);
    private val SwitchToBow: BooleanSetting = BooleanSetting("switch_to_bow", false);
    private val SwitchBack: BooleanSetting = BooleanSetting("switch_back", false);
    override val Stored: List<Setting<*>> = listOf(ShowBear, BearColor, ShowBow, BowColor, Tracer, ShowSpot, SpotColor, HideMobs, HideRadius, SpawnTitle, SpawnDing, AutoPull, SwitchToBow, SwitchBack);

    private class Target(val Body: Entity, val Color: Int);

    private var Targets: List<Target> = listOf();
    private var DroppedBows: List<Entity> = listOf();
    private var Fighting: Boolean = false;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to listOf(
            Switch("Spirit Bear", ShowBear),
            Color("Bear Color", BearColor),
            Switch("Spirit Bow", ShowBow),
            Color("Bow Color", BowColor),
            Switch("Tracer", Tracer),
            Switch("Block Markers", ShowSpot),
            Color("High Block", SpotColor)
        ), "Boss Room" to listOf(
            Switch("Spawn Title", SpawnTitle),
            Switch("Spawn Ding", SpawnDing),
            Switch("Hide Mobs Near Bow", HideMobs),
            Slider("Hide Radius", HideRadius, MIN_RADIUS, MAX_RADIUS),
            Switch("Auto Charge Bow", AutoPull).Danger(),
            Switch("Switch To Bow", SwitchToBow).Danger(),
            Switch("Switch Back To AOTV", SwitchBack).Danger()
        ));
    }

    fun WantsTitle(): Boolean {
        return Enabled && SpawnTitle.Value;
    }

    fun BearShade(): Int {
        return BearColor.Value;
    }

    fun OnSoon() {
        if (WantsTitle()) SpiritBears.Title.Start(SPAWN_MILLIS, SpawnDing.Value);
    }

    fun Hidden(Target: Entity): Boolean {
        if (!Enabled || !HideMobs.Value || DroppedBows.isEmpty() || !IsClutter(Target)) return false;
        val Radius: Double = HideRadius.Value.toDouble();
        return DroppedBows.any {
            Bow: Entity -> Bow.distanceToSqr(Target) <= Radius * Radius;
        };
    }

    private fun IsClutter(Target: Entity): Boolean {
        if (Target is ArmorStand) return Target.customName?.string?.contains(HEART) == true;
        return Target is Mob && Target !is Ghast;
    }

    private fun Slider(Label: String, Option: IntSetting, Minimum: Int, Maximum: Int): SettingRow {
        return Filling(Label, SliderWidget(Minimum, Maximum, Option.Value.coerceIn(Minimum, Maximum)) {
            Value: Int -> Option.Value = Value;
        }, SliderWidget.HEIGHT);
    }

    private fun Switch(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }

    private fun Color(Label: String, Option: IntSetting): SettingRow {
        return Fixed(Label, ColorWidget(Option.Value) {
            Value: Int -> Option.Value = Value;
        }, ColorWidget.WIDTH, ColorWidget.HEIGHT);
    }

    private fun Tick(Game: Minecraft) {
        Targets.forEach {
            Item: Target -> EntityHighlightUtil.Remove(Item.Body);
        };
        val Level: ClientLevel? = Game.level;
        Fighting = Enabled && Level != null && SpiritBears.InFight();
        SpiritBowReturn.Tick(Game, Fighting && SwitchBack.Value);
        SpiritBowPull.Tick(Game, Fighting && AutoPull.Value, SwitchToBow.Value);
        if (Level == null || !Fighting) {
            Reset();
            return;
        }
        Targets = Find(Level);
        Targets.forEach {
            Item: Target -> EntityHighlightUtil.Set(Item.Body, Item.Color, true);
        };
    }

    private fun Reset() {
        Targets = listOf();
        DroppedBows = listOf();
    }

    private fun Find(Level: ClientLevel): List<Target> {
        val Nearby: List<Entity> = Level.entitiesForRendering().filter {
            Body: Entity -> Body.isAlive && Body.y < CROWD_Y && (Body !is LivingEntity || !DeadMobs.IsDead(Body));
        };
        val Bears: List<Entity> = if (ShowBear.Value) Nearby.filter(::IsBear) else listOf();
        DroppedBows = Bows(Nearby);
        val Bows: List<Entity> = if (ShowBow.Value) DroppedBows else listOf();
        return Bears.map {
            Body: Entity -> Target(Body, BearColor.Value);
        } + Bows.map {
            Body: Entity -> Target(Body, BowColor.Value);
        };
    }

    private fun IsBear(Body: Entity): Boolean {
        return Body is Player && Body.uuid.version() != REAL_PLAYER_VERSION && Plain(Body.name.string).startsWith(BEAR);
    }

    private fun Bows(Nearby: List<Entity>): List<Entity> {
        val Stands: List<ArmorStand> = Nearby.filterIsInstance<ArmorStand>();
        val Holding: List<ArmorStand> = Stands.filter {
            Stand: ArmorStand -> Stand.mainHandItem.`is`(Items.BOW);
        };
        return Holding.ifEmpty {
            Stands.filter {
                Stand: ArmorStand -> Plain(Stand.customName?.string ?: "") == BOW;
            };
        };
    }

    private fun Plain(Text: String): String {
        return Text.replace(CODES, "").trim();
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled || !Fighting) return;
        if (ShowSpot.Value) WorldRenderUtil.WallBox(Context, SPOT, SpotColor.Value);
        if (ShowSpot.Value) WorldRenderUtil.WallBox(Context, MIDDLE, BearColor.Value);
        if (!Tracer.Value) return;
        for (Item: Target in Targets) WorldRenderUtil.Tracer(Context, Item.Body, Item.Color);
    }
}
