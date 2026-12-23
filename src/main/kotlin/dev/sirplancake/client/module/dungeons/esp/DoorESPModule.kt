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
import dev.sirplancake.client.util.hypixel.map.Room;
import dev.sirplancake.client.util.hypixel.map.RoomInfo;
import dev.sirplancake.client.util.hypixel.map.RoomState;
import dev.sirplancake.client.util.hypixel.map.RoomType;
import dev.sirplancake.client.util.hypixel.map.RouteFinder;
import dev.sirplancake.client.util.hypixel.map.WorldScan;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

object DoorESPModule : Module {
    private const val SCAN_TICKS: Int = 2;
    private const val HEIGHT: Double = 4.0;
    private const val WITHER_KEY: String = "RIGHT CLICK on a WITHER door to open it.";
    private const val BLOOD_KEY: String = "RIGHT CLICK on the BLOOD DOOR to open it.";
    private const val BLOOD_OPENED: String = "The BLOOD DOOR has been opened!";
    private val WITHER_OPENED: Regex = Regex("^(\\[[^]]+] )?\\w+ opened a WITHER door!$");
    private const val GOLDOR_START: String = "[BOSS] Goldor: Who dares trespass into my domain?";
    private const val GATE_BROKEN: String = "The gate has been destroyed!";
    private const val CORE_OPENED: String = "The Core entrance is opening!";
    private const val NO_GATES: Int = -1;
    private val GATES: List<AABB> = listOf(AABB(95.0, 114.0, 122.0, 106.0, 135.0, 125.0), AABB(18.0, 114.0, 127.0, 20.0, 135.0, 139.0), AABB(1.0, 114.0, 49.0, 15.0, 135.0, 52.0));
    private val CODES: Regex = Regex("§.");

    override val ID: String = "door_esp";
    override val Name: String = "Door ESP";
    override val Description: String = "Highlights dungeon doorways through walls and leads you to the next locked door on the way to Blood. Shows which of Goldor's gates are broken on F7 and M7.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override var Enabled: Boolean = false;
    private val RoomOnly: BooleanSetting = BooleanSetting("room_only", true);
    private val OpenColor: IntSetting = IntSetting("open_color", 0x3022C55E);
    private val ClosedColor: IntSetting = IntSetting("closed_color", 0x30A855F7);
    private val WitherColor: IntSetting = IntSetting("wither_color", 0x30555555);
    private val BloodColor: IntSetting = IntSetting("blood_color", 0x30EF4444);
    private val FairyColor: IntSetting = IntSetting("fairy_color", 0x50FFB6D9);
    private val PuzzleColor: IntSetting = IntSetting("puzzle_color", 0x30FF55FF);
    private val MinibossColor: IntSetting = IntSetting("miniboss_color", 0x30FFFF55);
    private val BloodRush: BooleanSetting = BooleanSetting("blood_rush", true);
    private val KeyColor: IntSetting = IntSetting("key_color", 0x5000FF50);
    private val NoKeyColor: IntSetting = IntSetting("no_key_color", 0x50FF4040);
    private val GateESP: BooleanSetting = BooleanSetting("gates", true);
    private val GateColor: IntSetting = IntSetting("gate_color", 0x50FF4040);
    private val BrokenGateColor: IntSetting = IntSetting("broken_gate_color", 0x5000FF50);
    override val Stored: List<Setting<*>> = listOf(RoomOnly, OpenColor, ClosedColor, WitherColor, BloodColor, FairyColor, PuzzleColor, MinibossColor, BloodRush, KeyColor, NoKeyColor, GateESP, GateColor, BrokenGateColor);

    private class Mark(val Area: AABB, val Color: Int);

    private var Doors: List<Door> = DungeonMap.Grid();
    private var Marks: List<Mark> = listOf();
    private var LastLevel: ClientLevel? = null;
    private var LastCell: Int = CurrentRoom.OUTSIDE;
    private var Ticks: Int = 0;
    private var Next: Door? = null;
    private var HasWitherKey: Boolean = false;
    private var HasBloodKey: Boolean = false;
    private var BrokenGates: Int = NO_GATES;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Options" to listOf(
            SettingRows.Toggle("My Room Only", RoomOnly),
            SettingRows.Toggle("Blood Rush Tracer", BloodRush),
            SettingRows.Toggle("Goldor Gates", GateESP)
        ), "Colors" to listOf(
            SettingRows.Color("Key Color", KeyColor),
            SettingRows.Color("No Key Color", NoKeyColor),
            SettingRows.Color("Open Color", OpenColor),
            SettingRows.Color("Closed Color", ClosedColor),
            SettingRows.Color("Wither Color", WitherColor),
            SettingRows.Color("Blood Color", BloodColor),
            SettingRows.Color("Fairy Color", FairyColor),
            SettingRows.Color("Puzzle Color", PuzzleColor),
            SettingRows.Color("Miniboss Color", MinibossColor),
            SettingRows.Color("Gate Color", GateColor),
            SettingRows.Color("Broken Gate", BrokenGateColor)
        ));
    }

    private fun Hear(Text: String) {
        when {
            Text == GOLDOR_START -> BrokenGates = 0;
            Text == CORE_OPENED -> BrokenGates = NO_GATES;
            Text == GATE_BROKEN -> if (BrokenGates != NO_GATES) BrokenGates++;
            Text.startsWith(WITHER_KEY) -> HasWitherKey = true;
            Text.startsWith(BLOOD_KEY) -> HasBloodKey = true;
            Text == BLOOD_OPENED -> {
                HasBloodKey = false;
                Advance(DoorType.BLOOD);
            }
            WITHER_OPENED.matches(Text) -> {
                HasWitherKey = false;
                Advance(DoorType.WITHER);
            }
        }
    }

    private fun Advance(Type: DoorType) {
        val Target: Door = Next ?: return;
        if (Target.Type == Type) Target.Opened = true;
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Self: LocalPlayer? = Game.player;
        if (Level !== LastLevel) {
            Doors = DungeonMap.Grid();
            HasWitherKey = false;
            HasBloodKey = false;
            BrokenGates = NO_GATES;
        }
        LastLevel = Level;
        if (!Enabled || Level == null || Self == null || !Dungeon.IsDungeon() || DungeonScore.InBoss) {
            Marks = listOf();
            Next = null;
            return;
        }
        val Here: Int = CurrentRoom.CellOf(Self);
        if (Ticks++ % SCAN_TICKS != 0 && Here == LastCell) return;
        LastCell = Here;
        val Rooms: List<RoomInfo?> = (0 until DungeonMap.SIZE * DungeonMap.SIZE).map {
            Cell: Int -> CurrentRoom.InfoAt(Level, Cell);
        };
        for (Target: Door in Doors) Scan(Level, Rooms, Target);
        Next = FindNext(Rooms, Self);
        Marks = Doors.mapNotNull {
            Target: Door -> MarkOf(Rooms, Target, Here);
        };
    }

    private fun Scan(Level: ClientLevel, Rooms: List<RoomInfo?>, Target: Door) {
        val First: RoomInfo? = Rooms[Target.First];
        val Second: RoomInfo? = Rooms[Target.Second];
        if (First != null && First === Second) return;
        WorldScan.ScanDoor(Level, Target, First?.Type == RoomType.ENTRANCE || Second?.Type == RoomType.ENTRANCE, First != null && Second != null);
    }

    private fun FindNext(Rooms: List<RoomInfo?>, Self: LocalPlayer): Door? {
        val Locked: List<Door> = Doors.filter(::IsLocked);
        if (Locked.isEmpty()) return null;
        return RouteFinder.Find(Group(Rooms), Doors).zipWithNext().firstNotNullOfOrNull {
            (From: Int, To: Int) -> Locked.firstOrNull {
                Target: Door -> Target.First == minOf(From, To) && Target.Second == maxOf(From, To);
            };
        } ?: Locked.minByOrNull {
            Target: Door -> WorldScan.DoorSpot(Target).distToCenterSqr(Self.position());
        };
    }

    private fun Group(Rooms: List<RoomInfo?>): List<Room> {
        return Rooms.indices.groupBy {
            Cell: Int -> Rooms[Cell];
        }.mapNotNull {
            (Info: RoomInfo?, Cells: List<Int>) -> if (Info == null) null else Room(Cells, Info, Info.Type, RoomState.UNDISCOVERED);
        };
    }

    private fun IsLocked(Target: Door): Boolean {
        return Target.Scanned && !Target.Opened && Target.IsKey();
    }

    private fun MarkOf(Rooms: List<RoomInfo?>, Target: Door, Here: Int): Mark? {
        val First: RoomInfo? = Rooms[Target.First];
        val Second: RoomInfo? = Rooms[Target.Second];
        if (First != null && First === Second) return null;
        val Mine: RoomInfo? = if (Here == CurrentRoom.OUTSIDE) null else Rooms[Here];
        val FromFirst: Boolean = Here == Target.First || (Mine != null && Mine === First);
        val FromSecond: Boolean = Here == Target.Second || (Mine != null && Mine === Second);
        val Near: Boolean = FromFirst || FromSecond;
        val Leading: Boolean = BloodRush.Value && Target === Next;
        if (!Target.Scanned || (RoomOnly.Value && !Near && !Leading)) return null;
        val Beyond: List<RoomType> = listOfNotNull(if (FromFirst) null else First?.Type, if (FromSecond) null else Second?.Type);
        val Color: Int = if (Target === Next || (Near && IsLocked(Target))) LockColor(Target) else ColorOf(Target, Beyond);
        return Mark(AreaOf(Target), Color);
    }

    private fun AreaOf(Target: Door): AABB {
        val Spot: BlockPos = WorldScan.DoorSpot(Target);
        return AABB(Spot.x - 1.0, Spot.y.toDouble(), Spot.z - 1.0, Spot.x + 2.0, Spot.y + HEIGHT, Spot.z + 2.0);
    }

    private fun LockColor(Target: Door): Int {
        val HasKey: Boolean = if (Target.Type == DoorType.BLOOD) HasBloodKey else HasWitherKey;
        return if (HasKey) KeyColor.Value else NoKeyColor.Value;
    }

    private fun ColorOf(Target: Door, Beyond: List<RoomType>): Int {
        if (RoomType.BLOOD in Beyond || (!Target.Opened && Target.Type == DoorType.BLOOD)) return BloodColor.Value;
        if (RoomType.FAIRY in Beyond) return FairyColor.Value;
        if (!Target.Opened && Target.Type == DoorType.WITHER) return WitherColor.Value;
        if (RoomType.PUZZLE in Beyond) return PuzzleColor.Value;
        if (RoomType.CHAMPION in Beyond) return MinibossColor.Value;
        return if (Target.Opened) OpenColor.Value else ClosedColor.Value;
    }

    private fun RenderGates(Context: WorldContext) {
        if (!Enabled || !GateESP.Value || BrokenGates == NO_GATES) return;
        for (Index: Int in GATES.indices) WorldRenderUtil.WallBox(Context, GATES[Index], if (Index < BrokenGates) BrokenGateColor.Value else GateColor.Value);
    }

    private fun Render(Context: WorldContext) {
        RenderGates(Context);
        for (Item: Mark in Marks) WorldRenderUtil.WallBox(Context, Item.Area, Item.Color);
        val Target: Door = Next ?: return;
        if (BloodRush.Value) WorldRenderUtil.PointTracer(Context, AreaOf(Target).center, LockColor(Target), true);
    }
}
