package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.world.phys.Vec3;

object MageBeamModule : Module {
    private const val WIDEST: Int = 20;
    private const val SHORTEST_MILLIS: Int = 100;
    private const val LONGEST_MILLIS: Int = 3000;
    private const val JOIN_MILLIS: Long = 250L;
    private const val RAYS: Int = 9;
    private const val FEWEST_POINTS: Int = 5;
    private const val MAX_GAP: Double = 1.0;
    private const val STRAIGHT: Double = 0.99;

    override val ID: String = "mage_beam";
    override val Name: String = "Mage Beam";
    override val Description: String = "Draws the beams that mages shoot in dungeons as solid lines in your colour instead of particles.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.1.0";
    override var Enabled: Boolean = false;
    private val BeamColor: IntSetting = IntSetting("color", 0xFF55FFFF.toInt());
    private val Thickness: IntSetting = IntSetting("thickness", 6, 1..WIDEST);
    private val Lifetime: IntSetting = IntSetting("lifetime", 1000, SHORTEST_MILLIS..LONGEST_MILLIS);
    private val HideParticles: BooleanSetting = BooleanSetting("hide_particles", true);
    override val Stored: List<Setting<*>> = listOf(BeamColor, Thickness, Lifetime, HideParticles);

    private class Beam(val Start: Vec3, var SeenAt: Long) {
        var End: Vec3 = Start;
        var Points: Int = 1;

        fun Reaches(Point: Vec3): Boolean {
            val Step: Vec3 = Point.subtract(End);
            return Step.length() <= MAX_GAP && (Points == 1 || Step.normalize().dot(End.subtract(Start).normalize()) > STRAIGHT);
        }
    }

    private class Spark(val Single: Beam, val Split: Beam?);

    private val Sparks: ArrayDeque<Spark> = ArrayDeque();
    private val Beams: MutableList<Beam> = mutableListOf();

    override fun Register() {
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Beam" to listOf(
            SettingRows.Color("Color", BeamColor),
            SettingRows.Slider("Thickness", Thickness, 1, WIDEST),
            SettingRows.Slider("Stays For (ms)", Lifetime, SHORTEST_MILLIS, LONGEST_MILLIS),
            SettingRows.Toggle("Hide Particles", HideParticles)
        ));
    }

    @JvmStatic
    fun OnFirework(Point: Vec3): Boolean {
        if (!Enabled || !Dungeon.IsDungeon()) return false;
        Add(Point, System.currentTimeMillis());
        return HideParticles.Value;
    }

    private fun Add(Point: Vec3, Now: Long) {
        val Last: Beam? = Sparks.lastOrNull()?.Single;
        if (Last?.End == Point) return;
        val Single: Beam = Extend(Last, Point, Now) ?: Beams.asReversed().firstNotNullOfOrNull {
            Shot: Beam -> Extend(Shot, Point, Now);
        } ?: Beam(Point, Now);
        val Split: Beam? = if (Single.Points >= FEWEST_POINTS) null else Extend(Sparks.getOrNull(Sparks.size - RAYS)?.Split, Point, Now) ?: Beam(Point, Now);
        Sparks.addLast(Spark(Single, Split));
        if (Sparks.size > RAYS) Sparks.removeFirst();
    }

    private fun Extend(Shot: Beam?, Point: Vec3, Now: Long): Beam? {
        if (Shot == null || Now - Shot.SeenAt > JOIN_MILLIS || !Shot.Reaches(Point)) return null;
        Shot.End = Point;
        Shot.SeenAt = Now;
        if (++Shot.Points == FEWEST_POINTS) Beams.add(Shot);
        return Shot;
    }

    private fun Render(Context: WorldContext) {
        val Now: Long = System.currentTimeMillis();
        Beams.removeIf {
            Shot: Beam -> !Enabled || Now - Shot.SeenAt > Lifetime.Value;
        };
        for (Shot: Beam in Beams) WorldRenderUtil.Path(Context, listOf(Shot.Start, Shot.End), BeamColor.Value, Width = Thickness.Value.toFloat());
    }
}