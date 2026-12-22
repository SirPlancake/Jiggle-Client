package dev.sirplancake.client.module.dungeons.esp;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.SightUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.version.WorldContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

class ESPMarks {
    companion object {
        private const val GLOW: String = "Glow";
        private const val BOX: String = "Box";
        private const val FILLED_BOX: String = "Filled Box";
        private const val NEAREST: Int = 8;
        private const val FURTHEST: Int = 48;
        private val STYLES: List<String> = listOf(GLOW, BOX, FILLED_BOX);

        fun Toggle(Label: String, Option: BooleanSetting): SettingRow {
            return Fixed(Label, SwitchWidget(Option.Value) {
                Value: Boolean -> Option.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
        }

        fun Color(Label: String, Option: IntSetting): SettingRow {
            return Fixed(Label, ColorWidget(Option.Value) {
                Value: Int -> Option.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT);
        }
    }

    class Mark(val Body: LivingEntity, val Color: Int, val Traced: Boolean);

    private val Style: StringSetting = StringSetting("style", GLOW);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    private val Range: IntSetting = IntSetting("range", FURTHEST);
    val Stored: List<Setting<*>> = listOf(Style, ThroughWalls, Range);
    private var Marks: List<Mark> = listOf();

    fun Rows(): List<SettingRow> {
        val Current: String = if (Style.Value in STYLES) Style.Value else GLOW;
        return listOf(
            Fixed("Style", SelectWidget(STYLES, setOf(Current)) {
                Chosen: Set<String> -> Chosen.firstOrNull()?.let {
                    Value: String -> Style.Value = Value;
                };
            }, SelectWidget.WIDTH, SelectWidget.HEIGHT),
            Toggle("Through Walls", ThroughWalls).Danger(),
            Filling("Max Distance", SliderWidget(NEAREST, FURTHEST, Range.Value.coerceIn(NEAREST, FURTHEST)) {
                Value: Int -> Range.Value = Value;
            }, SliderWidget.HEIGHT)
        );
    }

    fun InReach(Self: Entity, Target: LivingEntity): Boolean {
        return !Target.isDeadOrDying && Self.distanceTo(Target) <= Range.Value;
    }

    fun Visible(Target: LivingEntity): Boolean {
        return ThroughWalls.Value || SightUtil.CanSee(Target);
    }

    fun Show(Next: List<Mark>) {
        Marks = Next;
        EntityHighlightUtil.SetLayer(this, Next.filterNot(::Boxed).associate {
            Item: Mark -> Item.Body.id to Item.Color;
        });
    }

    fun Draw(Context: WorldContext) {
        val Delta: Float = Minecraft.getInstance().deltaTracker.getGameTimeDeltaPartialTick(false);
        for (Item: Mark in Marks) {
            if (Item.Body.isRemoved) continue;
            val Area: AABB = Item.Body.boundingBox.move(Item.Body.getPosition(Delta).subtract(Item.Body.position()));
            if (Boxed(Item)) WorldRenderUtil.EntityBox(Context, Area, Item.Color, Style.Value == FILLED_BOX, ThroughWalls.Value);
            if (Item.Traced && Visible(Item.Body)) WorldRenderUtil.PointTracer(Context, Area.center, Item.Color, ThroughWalls.Value);
        }
    }

    private fun Boxed(Item: Mark): Boolean {
        return Style.Value == BOX || Style.Value == FILLED_BOX || Item.Body.isInvisible;
    }
}
