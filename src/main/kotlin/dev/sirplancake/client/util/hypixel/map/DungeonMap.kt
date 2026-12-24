package dev.sirplancake.client.util.hypixel.map;

import dev.sirplancake.client.module.dungeons.misc.DungeonMapModule;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.server.level.ClientInformation;
import kotlin.math.roundToInt;

object DungeonMap {
    const val SIZE: Int = 6;
    const val CELLS: Int = SIZE * SIZE;
    private const val UPDATE_TICKS: Int = 5;
    private const val FAR_CHUNKS: Int = 16;
    private const val WARP_MILLIS: Long = 30000L;
    private const val SIDEBAR_MILLIS: Long = 10000L;
    private const val ROOM_GRACE_MILLIS: Long = 1500L;
    private const val BLOCKS: Double = 32.0;
    private const val MIDDLE: Double = -184.5;
    private val SECRETS: Regex = Regex("(\\d+)/(\\d+) Secrets");
    private val CODES: Regex = Regex("§.");
    private val WARP: Regex = Regex("^(\\[[^]]+] )?\\w+ entered (MM )?The Catacombs, .+!$", RegexOption.MULTILINE);
    private val FLOOR_SIZES: Map<Char, Pair<Int, Int>> = mapOf('E' to Pair(4, 4), '1' to Pair(4, 5), '2' to Pair(5, 5), '3' to Pair(5, 5), '4' to Pair(6, 5));

    var Picture: MapPicture = MapPicture(listOf(), listOf(), listOf(), SIZE, SIZE)
        private set;
    private var Doors: List<Door> = listOf();
    private var Infos: Array<RoomInfo?> = arrayOfNulls(CELLS);
    private var Types: Array<RoomType?> = arrayOfNulls(CELLS);
    private var States: Array<RoomState> = Array(CELLS) {
        _: Int -> RoomState.UNDISCOVERED;
    };
    private val Solid: BooleanArray = BooleanArray(CELLS);
    private var Paper: PaperMap = PaperMap();
    private var Counter: SecretCounter = SecretCounter();
    private var LastLevel: ClientLevel? = null;
    private var Ticks: Int = 0;
    private var Far: Boolean = false;
    private var InRun: Boolean = false;
    private var ExpectedUntil: Long = 0L;
    private var StandingIn: RoomInfo? = null;
    private var EnteredAt: Long = 0L;
    private var Shown: Boolean = false;

    fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (Overlay && Picture.Rooms.isNotEmpty()) HearSecrets(Message.string.replace(CODES, ""));
        };
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) HearChat(Message.string.replace(CODES, ""));
        };
    }

    @JvmStatic
    fun ViewDistance(Chosen: Int): Int {
        if (Minecraft.getInstance().connection == null) Far = false;
        return if (Far) maxOf(Chosen, FAR_CHUNKS) else Chosen;
    }

    fun ToCell(Position: Double): Float {
        return ((Position - MIDDLE) / BLOCKS).toFloat();
    }

    fun IsRoomCell(Cell: Int): Boolean {
        val Size: Pair<Int, Int> = FLOOR_SIZES[Dungeon.GetFloor()?.last()] ?: Pair(SIZE, SIZE);
        return Cell in 0 until CELLS && Cell % SIZE < Size.first && Cell / SIZE < Size.second;
    }

    fun SecretsFound(Target: Room, Info: RoomInfo): String {
        return Counter.Shown(Target, Info);
    }

    fun NameAt(Spot: PaperMap.Marker): String? {
        return Infos[Spot.Cell() ?: return null]?.Name;
    }

    fun IsCleared(Cell: Int): Boolean {
        return Picture.Rooms.any {
            Target: Room -> Cell in Target.Cells && (Target.State == RoomState.CLEARED || Target.State == RoomState.COMPLETE);
        };
    }

    fun IsBlood(Cell: Int): Boolean {
        return Picture.Rooms.any {
            Target: Room -> Target.Type == RoomType.BLOOD && Cell in Target.Cells;
        };
    }

    private fun ShowsAll(): Boolean {
        return DungeonMapModule.Enabled && DungeonMapModule.FullMap.Value;
    }

    private fun Tick(Game: Minecraft) {
        val World: ClientLevel? = Game.level;
        if (World !== LastLevel) {
            LastLevel = World;
            Reset();
            if (World != null) ExpectRun();
        }
        if (World == null) return;
        AskForChunks(Game);
        if (Ticks++ % UPDATE_TICKS != 0) return;
        if (!Dungeon.IsDungeon() || DungeonScore.InBoss) return;
        Update(Game, World);
    }

    private fun AskForChunks(Game: Minecraft) {
        val Wanted: Boolean = ShowsAll() && HypixelUtil.IsHypixel() && IsRun();
        if (Wanted == Far) return;
        val Before: Int = Game.options.buildPlayerInformation().viewDistance();
        Far = Wanted;
        val Information: ClientInformation = Game.options.buildPlayerInformation();
        if (Information.viewDistance() != Before) Game.connection?.send(ServerboundClientInformationPacket(Information));
    }

    private fun HearChat(Text: String) {
        if (WARP.containsMatchIn(Text)) ExpectedUntil = System.currentTimeMillis() + WARP_MILLIS;
    }

    private fun ExpectRun() {
        val Now: Long = System.currentTimeMillis();
        InRun = false;
        ExpectedUntil = if (Now < ExpectedUntil) Now + SIDEBAR_MILLIS else 0L;
    }

    private fun IsRun(): Boolean {
        if (!InRun && Dungeon.IsDungeon()) {
            InRun = true;
            ExpectedUntil = 0L;
        }
        return InRun || System.currentTimeMillis() < ExpectedUntil;
    }

    private fun Update(Game: Minecraft, World: ClientLevel) {
        val Markers: List<PaperMap.Marker>? = Paper.Read(Game, World);
        if (Markers != null) ReadPaper();
        if (Shown && !DungeonMapModule.Enabled) ForgetUnseen();
        Shown = DungeonMapModule.Enabled;
        Scan(World);
        Picture = Build();
        FollowPlayer(Game);
        DungeonTeam.Update(Game, Markers);
        Counter.Follow(Picture.Rooms, Markers ?: listOf(), StandingIn, DungeonScore.SecretsFound());
    }

    private fun FollowPlayer(Game: Minecraft) {
        val Current: RoomInfo? = InfoAt(Game.player ?: return);
        if (Current === StandingIn) return;
        StandingIn = Current;
        EnteredAt = System.currentTimeMillis();
    }

    private fun Scan(World: ClientLevel) {
        val Full: Boolean = ShowsAll();
        for (Cell: Int in 0 until CELLS) if (Infos[Cell] == null && (Full || IsSeen(Cell))) Infos[Cell] = WorldScan.FindRoom(World, Cell);
        for (Cell: Int in 0 until CELLS) if (Full && Infos[Cell] == null && !Solid[Cell]) Solid[Cell] = WorldScan.HasRoom(World, Cell);
        for (Target: Door in Doors) if (Full && !Target.Merged && MissingRoom(Target)) Target.Merged = WorldScan.IsMerged(World, Target);
        for (Target: Door in Doors) {
            if (SameKnownRoom(Target) || Target.Merged || (!Full && !Target.OnMap)) continue;
            WorldScan.ScanDoor(World, Target, IsEntrance(Target.First) || IsEntrance(Target.Second), Infos[Target.First] != null && Infos[Target.Second] != null);
        }
    }

    private fun ForgetUnseen() {
        for (Cell: Int in 0 until CELLS) if (!IsSeen(Cell)) Infos[Cell] = null;
        Solid.fill(false);
        Doors = Doors.map {
            Target: Door -> if (Target.OnMap) Target else Door(Target.First, Target.Second);
        };
    }

    private fun ReadPaper() {
        for (Cell: Int in 0 until CELLS) {
            val Type: RoomType? = Paper.TypeAt(Cell);
            if (Type == null) {
                if (Types[Cell] == RoomType.UNKNOWN) Types[Cell] = null;
                continue;
            }
            Types[Cell] = if (Type == RoomType.UNKNOWN) Types[Cell] ?: Type else Type;
            States[Cell] = Paper.StateAt(Cell, Type);
        }
        for (Target: Door in Doors) {
            val Type: DoorType = Paper.DoorAt(Target) ?: continue;
            if (Target.OnMap && Target.IsKey() && Type == DoorType.NORMAL) Target.Opened = true;
            Target.OnMap = true;
            Target.Type = WorldScan.Strongest(Target.Type, Type);
        }
    }

    private fun IsSeen(Cell: Int): Boolean {
        return Types[Cell] != null && Types[Cell] != RoomType.UNKNOWN;
    }

    private fun Build(): MapPicture {
        val Known: Pair<Int, Int> = if (Paper.Ready()) Pair(Paper.Columns(), Paper.Rows()) else FLOOR_SIZES[Dungeon.GetFloor()?.last()] ?: Pair(SIZE, SIZE);
        for (Cell: Int in 0 until CELLS) if (Cell % SIZE >= Known.first || Cell / SIZE >= Known.second) Solid[Cell] = false;
        val Used: List<Int> = (0 until CELLS).filter(::IsUsed);
        val Columns: Int = maxOf(Known.first, (Used.maxOfOrNull {
            Cell: Int -> Cell % SIZE;
        } ?: 0) + 1);
        val Rows: Int = maxOf(Known.second, (Used.maxOfOrNull {
            Cell: Int -> Cell / SIZE;
        } ?: 0) + 1);
        val Rooms: List<Room> = Group();
        return MapPicture(Rooms, Doors, RouteFinder.Find(Rooms, Doors), Columns, Rows);
    }

    private fun IsUsed(Cell: Int): Boolean {
        return Infos[Cell] != null || Types[Cell] != null || Solid[Cell];
    }

    private fun IsEntrance(Cell: Int): Boolean {
        return Infos[Cell]?.Type == RoomType.ENTRANCE || Types[Cell] == RoomType.ENTRANCE;
    }

    private fun MissingRoom(Target: Door): Boolean {
        return Infos[Target.First] == null || Infos[Target.Second] == null;
    }

    private fun SameKnownRoom(Target: Door): Boolean {
        val Info: RoomInfo = Infos[Target.First] ?: return false;
        return Info === Infos[Target.Second];
    }

    private fun Joined(Target: Door): Boolean {
        val First: RoomInfo? = Infos[Target.First];
        val Second: RoomInfo? = Infos[Target.Second];
        if (First != null && Second != null) return First === Second;
        if (Target.Merged) return true;
        val Type: RoomType = Types[Target.First] ?: return false;
        return Type != RoomType.UNKNOWN && Type == Types[Target.Second] && Paper.Ready() && Paper.Joined(Target);
    }

    private fun Group(): List<Room> {
        val Owner: IntArray = IntArray(CELLS) {
            Cell: Int -> Cell;
        };
        for (Target: Door in Doors) {
            if (!Joined(Target)) continue;
            val From: Int = Owner[Target.Second];
            val Into: Int = Owner[Target.First];
            for (Cell: Int in 0 until CELLS) if (Owner[Cell] == From) Owner[Cell] = Into;
        }
        return (0 until CELLS).filter(::IsUsed).groupBy {
            Cell: Int -> Owner[Cell];
        }.values.map(::MakeRoom);
    }

    private fun MakeRoom(Cells: List<Int>): Room {
        val Info: RoomInfo? = Cells.firstNotNullOfOrNull {
            Cell: Int -> Infos[Cell];
        };
        val Seen: RoomType? = Cells.mapNotNull {
            Cell: Int -> Types[Cell];
        }.firstOrNull {
            Type: RoomType -> Type != RoomType.UNKNOWN;
        };
        val State: RoomState = Cells.maxOf {
            Cell: Int -> States[Cell];
        };
        return Room(Cells, Info, Info?.Type ?: Seen ?: RoomType.UNKNOWN, State);
    }

    private fun HearSecrets(Text: String) {
        val Match: MatchResult = SECRETS.find(Text) ?: return;
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return;
        val Info: RoomInfo = InfoAt(Player) ?: return;
        if (Info !== StandingIn || System.currentTimeMillis() - EnteredAt < ROOM_GRACE_MILLIS) return;
        if (Match.groupValues[2].toInt() == Info.Secrets) Counter.Hear(Info, Match.groupValues[1].toInt());
    }

    private fun InfoAt(Player: LocalPlayer): RoomInfo? {
        val Column: Int = ToCell(Player.x).roundToInt();
        val Row: Int = ToCell(Player.z).roundToInt();
        if (Column !in 0 until SIZE || Row !in 0 until SIZE) return null;
        return Infos[Row * SIZE + Column];
    }

    private fun Reset() {
        Infos = arrayOfNulls(CELLS);
        Types = arrayOfNulls(CELLS);
        States.fill(RoomState.UNDISCOVERED);
        Solid.fill(false);
        StandingIn = null;
        Paper = PaperMap();
        Counter = SecretCounter();
        DungeonTeam.Clear();
        Doors = Grid();
        Picture = MapPicture(listOf(), Doors, listOf(), SIZE, SIZE);
    }

    fun Grid(): List<Door> {
        return (0 until CELLS).flatMap {
            Cell: Int -> listOfNotNull(
                if (Cell % SIZE < SIZE - 1) Door(Cell, Cell + 1) else null,
                if (Cell / SIZE < SIZE - 1) Door(Cell, Cell + SIZE) else null
            );
        };
    }
}
