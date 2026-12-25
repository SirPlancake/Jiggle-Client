package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.phys.AABB;

object BlazeModule : Module {
    private const val ROOM_SIZE: Double = 31.0;
    private const val ROOM_BOTTOM: Double = 0.0;
    private const val ROOM_TOP: Double = 256.0;
    private const val DOOR_Y: Double = 69.0;
    private const val BODY_REACH: Double = -3.0;
    private const val MIN_BLAZES: Int = 3;
    private const val NO_ROOM: Int = Int.MIN_VALUE;
    private val HEALTH: Regex = Regex("Blaze [\\d,]+/([\\d,]+)❤");

    override val ID: String = "blaze";
    override val Name: String = "Higher or Lower";
    override val Description: String = "Highlights the blazes in the order they need to be killed.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val FirstColor: IntSetting = IntSetting("first_color", 0x5500FF50);
    private val SecondColor: IntSetting = IntSetting("second_color", 0x55FFAA00);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(FirstColor, SecondColor, Tracer, ThroughWalls);

    private class Target(val Body: Blaze, val Health: Int);

    private var Order: List<Blaze> = listOf();
    private var Descending: Boolean? = null;
    private var RoomX: Int = NO_ROOM;
    private var RoomZ: Int = NO_ROOM;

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
            Fixed("First Color", ColorWidget(FirstColor.Value) {
                Value: Int -> FirstColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Second Color", ColorWidget(SecondColor.Value) {
                Value: Int -> SecondColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Tracer", SwitchWidget(Tracer.Value) {
                Value: Boolean -> Tracer.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger()
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Player: LocalPlayer? = Game.player;
        if (!Enabled || Level == null || Player == null || !HypixelUtil.IsDungeon()) {
            Clear();
            return;
        }
        val MinX: Int = Dungeon.RoomCorner(Player.x);
        val MinZ: Int = Dungeon.RoomCorner(Player.z);
        if (MinX != RoomX || MinZ != RoomZ) {
            Clear();
            RoomX = MinX;
            RoomZ = MinZ;
        }
        val Found: List<Target> = Find(Level, MinX, MinZ);
        if (Descending == null && Found.size >= MIN_BLAZES) {
            val Below: Boolean = Found.map {
                Item: Target -> Item.Body.y;
            }.average() < DOOR_Y;
            Descending = Below;
            JiggleClient.LOGGER.info("Higher or Lower: blazes are {} the door, killing {} health first", if (Below) "below" else "above", if (Below) "highest" else "lowest");
        }
        val Sorted: List<Target> = Found.sortedBy {
            Item: Target -> Item.Health;
        };
        val Next: List<Blaze> = (if (Descending == true) Sorted.reversed() else Sorted).map {
            Item: Target -> Item.Body;
        };
        Order.forEach(EntityHighlightUtil::Remove);
        Order = Next;
        Order.getOrNull(0)?.let {
            Body: Blaze -> EntityHighlightUtil.Set(Body, FirstColor.Value, ThroughWalls.Value);
        };
        Order.getOrNull(1)?.let {
            Body: Blaze -> EntityHighlightUtil.Set(Body, SecondColor.Value, ThroughWalls.Value);
        };
    }

    private fun Find(Level: ClientLevel, MinX: Int, MinZ: Int): List<Target> {
        val Area: AABB = AABB(MinX.toDouble(), ROOM_BOTTOM, MinZ.toDouble(), MinX + ROOM_SIZE, ROOM_TOP, MinZ + ROOM_SIZE);
        val Found: MutableList<Target> = mutableListOf();
        for (Stand: ArmorStand in Level.getEntitiesOfClass(ArmorStand::class.java, Area)) {
            val Label: Component = Stand.customName ?: continue;
            val Health: Int = HEALTH.find(Label.string)?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull() ?: continue;
            val Body: Blaze = Level.getEntitiesOfClass(Blaze::class.java, Stand.boundingBox.expandTowards(0.0, BODY_REACH, 0.0)).firstOrNull() ?: continue;
            val Known: Boolean = Found.any {
                Item: Target -> Item.Body === Body;
            };
            if (!Known) Found.add(Target(Body, Health));
        }
        return Found;
    }

    private fun Clear() {
        Order.forEach(EntityHighlightUtil::Remove);
        Order = listOf();
        Descending = null;
        RoomX = NO_ROOM;
        RoomZ = NO_ROOM;
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled || Order.isEmpty()) return;
        if (Tracer.Value) WorldRenderUtil.Tracer(Context, Order[0], FirstColor.Value, ThroughWalls.Value);
    }
}
