package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.version.FadingVertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import java.util.Collections;
import java.util.WeakHashMap;

object HidePlayersModule : Module {
    private const val REAL_PLAYER_VERSION: Int = 4;
    private const val MIN_RANGE: Int = 1;
    private const val MAX_RANGE: Int = 65;
    private const val INFINITY: String = "∞";
    private const val MAX_OPACITY: Int = 100;
    private const val WHITE: Int = 0xFFFFFF;
    private const val FULL_ALPHA: Int = 255;
    private const val ALPHA_SHIFT: Int = 24;

    override val ID: String = "hide_players";
    override val Name: String = "Hide Players";
    override val Description: String = "Makes nearby players see-through at your chosen opacity, or hides them completely.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val Transparent: BooleanSetting = BooleanSetting("transparent", true);
    private val Opacity: IntSetting = IntSetting("opacity", 25);
    private val Range: IntSetting = IntSetting("range", 8);
    private val IgnoreNPCs: BooleanSetting = BooleanSetting("ignore_npcs", true);
    private val OnlyDungeons: BooleanSetting = BooleanSetting("only_dungeons", false);
    private val Ghosts: MutableSet<LivingEntityRenderState> = Collections.newSetFromMap(WeakHashMap());
    private val FadedItems: MutableSet<IntArray> = Collections.newSetFromMap(WeakHashMap());
    override val Stored: List<Setting<*>> = listOf(Transparent, Opacity, Range, IgnoreNPCs, OnlyDungeons);

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Players" to listOf(
            Switch("Transparent", Transparent),
            Filling("Opacity (%)", SliderWidget(0, MAX_OPACITY, Opacity.Value.coerceIn(0, MAX_OPACITY)) {
                Value: Int -> Opacity.Value = Value;
            }, SliderWidget.HEIGHT),
            Switch("Ignore NPCs", IgnoreNPCs)
        ), "Where" to listOf(
            Filling("Within (blocks)", SliderWidget(MIN_RANGE, MAX_RANGE, Range.Value.coerceIn(MIN_RANGE, MAX_RANGE), ::RangeLabel) {
                Value: Int -> Range.Value = Value;
            }, SliderWidget.HEIGHT),
            Switch("Only In Dungeons", OnlyDungeons)
        ));
    }

    private fun RangeLabel(Value: Int): String {
        return if (Value >= MAX_RANGE) INFINITY else Value.toString();
    }

    private fun Switch(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }

    fun Hidden(Target: Entity): Boolean {
        return !Transparent.Value && Affects(Target);
    }

    var Fading: Boolean = false
        private set;

    private var InWorld: Boolean = false;

    fun EnterWorld() {
        InWorld = true;
    }

    fun LeaveWorld() {
        InWorld = false;
    }

    fun Tint(State: LivingEntityRenderState, Original: Int): Int {
        if (State !in Ghosts) return Original;
        return GhostColor();
    }

    fun Begin(State: LivingEntityRenderState) {
        Fading = State in Ghosts;
    }

    fun End() {
        Fading = false;
    }

    fun FadeModel(Color: Int): Int {
        return if (Fading && ARGB.alpha(Color) == FULL_ALPHA) ARGB.multiply(Color, GhostColor()) else Color;
    }

    fun MarkItem(Tints: IntArray): IntArray {
        if (!Fading) return Tints;
        val Marked: IntArray = Tints.copyOf();
        FadedItems.add(Marked);
        return Marked;
    }

    fun ItemFaded(Tints: IntArray): Boolean {
        return Tints in FadedItems;
    }

    fun FadeItem(Color: Int, Tints: IntArray): Int {
        return if (ItemFaded(Tints)) ARGB.multiply(Color, GhostColor()) else Color;
    }

    fun FadeGeometry(Renderer: SubmitNodeCollector.CustomGeometryRenderer): SubmitNodeCollector.CustomGeometryRenderer {
        if (!Fading) return Renderer;
        val Tint: Int = GhostColor();
        return SubmitNodeCollector.CustomGeometryRenderer {
            Pose: PoseStack.Pose, Consumer: VertexConsumer ->
            Renderer.render(Pose, FadingVertexConsumer(Consumer, Tint));
        };
    }

    private fun GhostColor(): Int {
        return ((Opacity.Value * FULL_ALPHA / MAX_OPACITY) shl ALPHA_SHIFT) or WHITE;
    }

    fun Apply(Target: Entity, State: LivingEntityRenderState) {
        Ghosts.remove(State);
        if (!InWorld || !Transparent.Value || !Affects(Target)) return;
        if (State.isInvisible && !State.isInvisibleToPlayer) return;
        Ghosts.add(State);
        State.isInvisible = true;
    }

    private fun Affects(Target: Entity): Boolean {
        if (!Enabled || Target !is Player) return false;
        val Self: LocalPlayer = Minecraft.getInstance().player ?: return false;
        if (Target === Self) return false;
        if (IgnoreNPCs.Value && Target.uuid.version() != REAL_PLAYER_VERSION) return false;
        if (OnlyDungeons.Value && !HypixelUtil.IsDungeon()) return false;
        return Range.Value >= MAX_RANGE || Target.distanceToSqr(Self) <= (Range.Value * Range.Value).toDouble();
    }
}
