package dev.sirplancake.client.module.dungeons.esp;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import dev.sirplancake.client.util.hypixel.map.CurrentRoom;
import dev.sirplancake.client.util.hypixel.map.Door;
import dev.sirplancake.client.util.hypixel.map.DoorType;
import dev.sirplancake.client.util.hypixel.map.DungeonMap;
import dev.sirplancake.client.util.hypixel.map.RoomInfo;
import dev.sirplancake.client.util.hypixel.map.RoomType;
import dev.sirplancake.client.util.hypixel.map.WorldScan;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

object DoorESPModule : Module {
    private const val SCAN_TICKS: Int = 2;
    private const val HEIGHT: Double = 4.0;

    override val ID: String = "door_esp";
    override val Name: String = "Door ESP";
    override val Description: String = "Highlights dungeon doorways through walls, coloured by what is behind them.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override var Enabled: Boolean = false;
    private val RoomOnly: BooleanSetting = BooleanSetting("room_only", true);
    private val OpenColor: IntSetting = IntSetting("open_color", 0x3022C55E);
    private val ClosedColor: IntSetting = IntSetting("closed_color", 0x30A855F7);
    private val WitherColor: IntSetting = IntSetting("wither_color", 0x30555555);
    private val BloodColor: IntSetting = IntSetting("blood_color", 0x30EF4444);
    private val PuzzleColor: IntSetting = IntSetting("puzzle_color", 0x30FF55FF);
    private val MinibossColor: IntSetting = IntSetting("miniboss_color", 0x30FFFF55);
    override val Stored: List<Setting<*>> = listOf(RoomOnly, OpenColor, ClosedColor, WitherColor, BloodColor, PuzzleColor, MinibossColor);

    private class Mark(val Area: AABB, val Color: Int);

    private var Doors: List<Door> = DungeonMap.Grid();
    private var Marks: List<Mark> = listOf();
    private var LastLevel: ClientLevel? = null;
    private var LastCell: Int = CurrentRoom.OUTSIDE;
    private var Ticks: Int = 0;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Doors" to listOf(
            SettingRows.Toggle("My Room Only", RoomOnly),
            SettingRows.Color("Open Color", OpenColor),
            SettingRows.Color("Closed Color", ClosedColor),
            SettingRows.Color("Wither Color", WitherColor)
        ), "Rooms" to listOf(
            SettingRows.Color("Blood Color", BloodColor),
            SettingRows.Color("Puzzle Color", PuzzleColor),
            SettingRows.Color("Miniboss Color", MinibossColor)
        ));
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Self: LocalPlayer? = Game.player;
        if (Level !== LastLevel) Doors = DungeonMap.Grid();
        LastLevel = Level;
        if (!Enabled || Level == null || Self == null || !Dungeon.IsDungeon() || DungeonScore.InBoss) {
            Marks = listOf();
            return;
        }
        val Here: Int = CurrentRoom.CellOf(Self);
        if (Ticks++ % SCAN_TICKS != 0 && Here == LastCell) return;
        LastCell = Here;
        val Rooms: List<RoomInfo?> = (0 until DungeonMap.SIZE * DungeonMap.SIZE).map {
            Cell: Int -> CurrentRoom.InfoAt(Level, Cell);
        };
        Marks = Doors.mapNotNull {
            Target: Door -> MarkOf(Level, Rooms, Target, Here);
        };
    }

    private fun MarkOf(Level: ClientLevel, Rooms: List<RoomInfo?>, Target: Door, Here: Int): Mark? {
        val First: RoomInfo? = Rooms[Target.First];
        val Second: RoomInfo? = Rooms[Target.Second];
        if (First != null && First === Second) return null;
        val Mine: RoomInfo? = if (Here == CurrentRoom.OUTSIDE) null else Rooms[Here];
        val FromFirst: Boolean = Here == Target.First || (Mine != null && Mine === First);
        val FromSecond: Boolean = Here == Target.Second || (Mine != null && Mine === Second);
        if (RoomOnly.Value && !FromFirst && !FromSecond) return null;
        WorldScan.ScanDoor(Level, Target, First?.Type == RoomType.ENTRANCE || Second?.Type == RoomType.ENTRANCE, First != null && Second != null);
        if (!Target.Scanned) return null;
        val Beyond: List<RoomType> = listOfNotNull(if (FromFirst) null else First?.Type, if (FromSecond) null else Second?.Type);
        val Spot: BlockPos = WorldScan.DoorSpot(Target);
        return Mark(AABB(Spot.x - 1.0, Spot.y.toDouble(), Spot.z - 1.0, Spot.x + 2.0, Spot.y + HEIGHT, Spot.z + 2.0), ColorOf(Target, Beyond));
    }

    private fun ColorOf(Target: Door, Beyond: List<RoomType>): Int {
        if (!Target.Opened && Target.Type == DoorType.WITHER) return WitherColor.Value;
        if (RoomType.BLOOD in Beyond || (!Target.Opened && Target.Type == DoorType.BLOOD)) return BloodColor.Value;
        if (RoomType.PUZZLE in Beyond) return PuzzleColor.Value;
        if (RoomType.CHAMPION in Beyond) return MinibossColor.Value;
        return if (Target.Opened) OpenColor.Value else ClosedColor.Value;
    }

    private fun Render(Context: WorldContext) {
        for (Item: Mark in Marks) WorldRenderUtil.WallBox(Context, Item.Area, Item.Color);
    }
}
