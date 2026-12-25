package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

object ArrowTracerModule : Module {
    private const val SHORTBOW: String = "Shortbow";
    private const val TERMINATOR: String = "Terminator";
    private const val QUARTER_TURN: Float = 90.0f;
    private const val HAND_FORWARD: Double = 0.6;
    private const val HAND_SIDE: Double = 0.45;
    private const val HAND_DOWN: Double = 0.18;
    private const val PATH_STEPS: Int = 4;
    private const val SIDE_DROP: Double = 0.5;
    private const val FULL_SPEED: Double = 3.0;
    private const val MIN_POWER: Float = 0.1f;
    private const val DRAG: Double = 0.99;
    private const val GRAVITY: Double = 0.05;
    private const val START_DROP: Double = 0.1;
    private const val HIT_MARGIN: Float = 0.3f;
    private const val MAX_TICKS: Int = 100;
    private const val MARKER_SIZE: Double = 0.3;
    private const val REAL_PLAYER_VERSION: Int = 4;
    private val STRAIGHT: List<Float> = listOf(0.0f);
    private val TERMINATOR_TURNS: List<Float> = listOf(-5.0f, 0.0f, 5.0f);

    override val ID: String = "arrow_tracer";
    override val Name: String = "Arrow Tracer";
    override val Description: String = "Shows where your arrow will fly and land while you hold a bow, and makes the target glow.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val ShowPath: BooleanSetting = BooleanSetting("path", true);
    private val PathColor: IntSetting = IntSetting("path_color", 0x55FFFFFF);
    private val Glow: BooleanSetting = BooleanSetting("glow", true);
    private val GlowColor: IntSetting = IntSetting("glow_color", 0x5500FF50);
    override val Stored: List<Setting<*>> = listOf(ShowPath, PathColor, Glow, GlowColor);

    private class Shot(val Points: List<Vec3>, val Target: Entity?, val Landed: Boolean);

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> if (!Enabled || Game.level == null) EntityHighlightUtil.ClearAim();
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> if (Enabled) Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Path" to listOf(
            Switch("Show Path", ShowPath),
            Color("Path Color", PathColor)
        ), "Target" to listOf(
            Switch("Glow", Glow),
            Color("Glow Color", GlowColor)
        ));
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

    private fun Render(Context: WorldContext) {
        EntityHighlightUtil.ClearAim();
        val Game: Minecraft = Minecraft.getInstance();
        val Self: LocalPlayer = Game.player ?: return;
        val Power: Float = Power(Self);
        if (Power < MIN_POWER) return;
        val Delta: Float = Game.deltaTracker.getGameTimeDeltaPartialTick(false);
        val Hand: Vec3 = Self.getEyePosition(Delta).subtract(0.0, START_DROP, 0.0).add(HandOffset(Self, Delta));
        for (Turn: Float in Turns(Self.mainHandItem)) Show(Context, Trace(Self, Power, Turn, Delta), Hand);
    }

    private fun Show(Context: WorldContext, Result: Shot, Hand: Vec3) {
        val Target: Entity? = Result.Target;
        if (Glow.Value && Target != null) EntityHighlightUtil.Aim(Target, GlowColor.Value);
        if (!ShowPath.Value) return;
        WorldRenderUtil.Path(Context, FromHand(Result.Points, Hand), PathColor.Value);
        if (Result.Landed) WorldRenderUtil.Box(Context, AABB.ofSize(Result.Points.last(), MARKER_SIZE, MARKER_SIZE, MARKER_SIZE), if (Target == null) PathColor.Value else GlowColor.Value);
    }

    private fun Turns(Held: ItemStack): List<Float> {
        return if (Held.hoverName.string.contains(TERMINATOR)) TERMINATOR_TURNS else STRAIGHT;
    }

    private fun HandOffset(Self: LocalPlayer, Delta: Float): Vec3 {
        val Pitch: Float = Self.getViewXRot(Delta);
        val Yaw: Float = Self.getViewYRot(Delta);
        val Side: Double = if (Self.mainArm == HumanoidArm.LEFT) -HAND_SIDE else HAND_SIDE;
        return Self.getViewVector(Delta).scale(HAND_FORWARD)
            .add(Vec3.directionFromRotation(0.0f, Yaw + QUARTER_TURN).scale(Side))
            .add(Vec3.directionFromRotation(Pitch + QUARTER_TURN, Yaw).scale(HAND_DOWN));
    }

    private fun FromHand(Points: List<Vec3>, Hand: Vec3): List<Vec3> {
        val Start: Vec3 = Points.first();
        val Reach: Double = Start.distanceTo(Points.last()).coerceAtLeast(MARKER_SIZE);
        return Smooth(Points).map {
            Point: Vec3 ->
            val Left: Double = (1.0 - Start.distanceTo(Point) / Reach).coerceAtLeast(0.0);
            Point.add(Hand.subtract(Start).scale(Left));
        };
    }

    private fun Smooth(Points: List<Vec3>): List<Vec3> {
        return Points.zipWithNext().flatMap {
            Pair: Pair<Vec3, Vec3> -> (0 until PATH_STEPS).map {
                Step: Int -> Pair.first.lerp(Pair.second, Step.toDouble() / PATH_STEPS);
            };
        } + Points.last();
    }

    private fun Power(Self: LocalPlayer): Float {
        val Held: ItemStack = Self.mainHandItem;
        if (Held.item !is BowItem) return 0.0f;
        if (!Self.isUsingItem || IsShortbow(Held)) return 1.0f;
        return BowItem.getPowerForTime(Self.ticksUsingItem);
    }

    private fun IsShortbow(Held: ItemStack): Boolean {
        return Held.get(DataComponents.LORE)?.lines()?.any {
            Line: Component -> Line.string.contains(SHORTBOW);
        } == true;
    }

    private fun Trace(Self: LocalPlayer, Power: Float, Turn: Float, Delta: Float): Shot {
        var Spot: Vec3 = Self.getEyePosition(Delta).subtract(0.0, START_DROP, 0.0);
        var Motion: Vec3 = Vec3.directionFromRotation(Self.getViewXRot(Delta), Self.getViewYRot(Delta) + Turn).scale(Power * FULL_SPEED);
        val Points: MutableList<Vec3> = mutableListOf(Spot);
        val Side: Boolean = Turn != 0.0f;
        if (Side) {
            val Eye: Vec3 = Spot;
            Spot = Beside(Self, Eye, Self.getViewVector(Delta).scale(Power * FULL_SPEED));
            Points[0] = Spot.subtract(Motion.normalize().scale(Eye.distanceTo(Spot)));
            Points.add(Spot);
            Motion = Motion.scale(DRAG);
        }
        for (Tick: Int in 0 until MAX_TICKS) {
            val Wall: BlockHitResult = Clip(Self, Spot, Spot.add(Motion));
            val Next: Vec3 = Wall.location;
            val Struck: Entity? = Struck(Self, Spot, Next);
            if (Struck != null) {
                Points.add(Struck.boundingBox.inflate(HIT_MARGIN.toDouble()).clip(Spot, Next).orElse(Next));
                return Shot(Points, Struck, true);
            }
            Points.add(Next);
            if (Wall.type != HitResult.Type.MISS) return Shot(Points, null, true);
            Spot = Next;
            if (!Side || Tick > 0) Motion = Motion.scale(DRAG).subtract(0.0, GRAVITY, 0.0);
        }
        return Shot(Points, null, false);
    }

    private fun Beside(Self: LocalPlayer, Start: Vec3, Motion: Vec3): Vec3 {
        val Ahead: Vec3 = Clip(Self, Start, Start.add(Motion)).location;
        return Clip(Self, Ahead, Ahead.subtract(0.0, SIDE_DROP, 0.0)).location;
    }

    private fun Clip(Self: LocalPlayer, Start: Vec3, End: Vec3): BlockHitResult {
        return Self.level().clip(ClipContext(Start, End, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Self));
    }

    private fun Struck(Self: LocalPlayer, Start: Vec3, End: Vec3): Entity? {
        val Area: AABB = AABB(Start, End).inflate(1.0);
        val Hit: EntityHitResult? = ProjectileUtil.getEntityHitResult(Self.level(), Self, Start, End, Area, ::CanHit, HIT_MARGIN);
        return Hit?.entity;
    }

    private fun CanHit(Target: Entity): Boolean {
        if (Target !is LivingEntity || Target is ArmorStand || !Target.isAlive || Target.isSpectator) return false;
        return Target !is Player || Target.uuid.version() != REAL_PLAYER_VERSION;
    }
}
