package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import dev.sirplancake.client.util.hypixel.ServerClock;
import dev.sirplancake.client.util.hypixel.map.CurrentRoom;
import dev.sirplancake.client.util.hypixel.map.DungeonMap;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

object BloodCampModule : Module {
    private const val WATCHER: String = "[BOSS] The Watcher: ";
    private const val FIRST_DONE: String = WATCHER + "Let's see how you can handle this.";
    private const val ALL_DONE: String = WATCHER + "You have proven yourself. You may pass.";
    private const val TICKS_PER_SECOND: Double = 20.0;
    private const val SOON: Long = 30L;
    private const val VERY_SOON: Long = 10L;
    private const val WAIT_COLOR: Int = 0xFF55FF55.toInt();
    private const val SOON_COLOR: Int = 0xFFFFAA00.toInt();
    private const val NOW_COLOR: Int = 0xFFFF5555.toInt();
    private const val WATCHER_REACH: Double = 6.0;
    private const val HEAD_HEIGHT: Double = 1.75;
    private const val TEXT_HEIGHT: Double = 2.9;
    private const val TEXT_SCALE: Float = 0.06f;
    private val BOX: AABB = AABB(-0.5, 1.25, -0.5, 0.5, 2.25, 0.5);
    private val CODES: Regex = Regex("§.");

    override val ID: String = "blood_camp";
    override val Name: String = "Blood Camp";
    override val Description: String = "Shows where and when the Watcher's mobs spawn.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.1.0";
    override var Enabled: Boolean = false;
    private val BoxColor: IntSetting = IntSetting("color", 0x55FF5555);
    private val ShowLine: BooleanSetting = BooleanSetting("line", true);
    private val ShowTime: BooleanSetting = BooleanSetting("time", true);
    override val Stored: List<Setting<*>> = listOf(BoxColor, ShowLine, ShowTime);

    private val Heads: MutableMap<ArmorStand, BloodHead> = mutableMapOf();
    private var Run: Int = 0;
    private var Opened: Boolean = false;
    private var Later: Boolean = false;
    private var Done: Boolean = false;

    override fun Register() {
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Spawns" to listOf(
            SettingRows.Color("Box Color", BoxColor),
            SettingRows.Toggle("Line To Spawn", ShowLine),
            SettingRows.Toggle("Time Left", ShowTime)
        ));
    }

    private fun Hear(Text: String) {
        if (!Text.startsWith(WATCHER)) return;
        if (Run != DungeonScore.Run) Reset();
        Opened = true;
        if (Text == FIRST_DONE) Later = true;
        if (Text == ALL_DONE) Done = true;
    }

    private fun Reset() {
        Run = DungeonScore.Run;
        Opened = false;
        Later = false;
        Done = false;
    }

    private fun Tick(Game: Minecraft) {
        if (Run != DungeonScore.Run) Reset();
        val Level: ClientLevel? = Game.level;
        if (!Enabled || Level == null || !Opened || Done || !Dungeon.IsClearing()) {
            Heads.clear();
            return;
        }
        Track(Level);
    }

    private fun Track(Level: ClientLevel) {
        val Stands: List<ArmorStand> = Level.entitiesForRendering().filterIsInstance<ArmorStand>().filter(::IsHead);
        Heads.keys.retainAll(Stands.toSet());
        for (Stand: ArmorStand in Stands) {
            val Place: Vec3 = Stand.positionCodec.base;
            Heads.getOrPut(Stand) {
                BloodHead(Place);
            }.Move(Place, ServerClock.Now, Later) {
                Start: Vec3 -> HasWatcher(Level, Start);
            };
        }
    }

    private fun HasWatcher(Level: ClientLevel, Start: Vec3): Boolean {
        return Level.getEntitiesOfClass(Zombie::class.java, AABB(Start, Start).inflate(WATCHER_REACH)).any {
            Mob: Zombie -> Mob.getItemBySlot(EquipmentSlot.HEAD).`is`(Items.PLAYER_HEAD);
        };
    }

    private fun IsHead(Stand: ArmorStand): Boolean {
        return Stand.isAlive && Stand.getItemBySlot(EquipmentSlot.HEAD).`is`(Items.PLAYER_HEAD) && DungeonMap.IsBlood(CurrentRoom.CellOf(Stand));
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled || Heads.isEmpty()) return;
        val Now: Long = ServerClock.Now;
        for ((Stand: ArmorStand, Head: BloodHead) in Heads) if (Head.Flies(Now)) Draw(Context, Stand, Head.Spot(), Head.Left(Now));
    }

    private fun Draw(Context: WorldContext, Stand: ArmorStand, Spot: Vec3, Left: Long) {
        WorldRenderUtil.Box(Context, BOX.move(Spot), BoxColor.Value);
        if (ShowLine.Value) {
            val Place: Vec3 = Stand.getPosition(Minecraft.getInstance().deltaTracker.getGameTimeDeltaPartialTick(false));
            WorldRenderUtil.Path(Context, listOf(Place.add(0.0, HEAD_HEIGHT, 0.0), Spot.add(0.0, HEAD_HEIGHT, 0.0)), BoxColor.Value);
        }
        if (ShowTime.Value) WorldRenderUtil.Text(Context, Spot.add(0.0, TEXT_HEIGHT, 0.0), TimeText(Left), TimeColor(Left), TEXT_SCALE);
    }

    private fun TimeText(Left: Long): String {
        return if (Left > 0L) NumberUtil.Decimal(Left / TICKS_PER_SECOND, 1) + "s" else "Now!";
    }

    private fun TimeColor(Left: Long): Int {
        if (Left > SOON) return WAIT_COLOR;
        return if (Left > VERY_SOON) SOON_COLOR else NOW_COLOR;
    }
}