package dev.sirplancake.client.util.hypixel.map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import java.lang.ref.WeakReference;
import kotlin.math.roundToInt;

class PaperMap {
    companion object {
        private const val PIXELS: Int = 128;
        private const val MAP_SLOT: Int = 8;
        private const val GAP: Int = 4;
        private const val SIDE: Int = 4;
        private const val EMPTY: Int = 0;
        private const val RED: Int = 18;
        private const val GREEN: Int = 30;
        private const val WHITE: Int = 34;
        private const val BLACK: Int = 119;
        private const val TURN_STEP: Float = 22.5f;
        private val ROOM_SIZES: Set<Int> = setOf(16, 18);
        private val FRESH: MutableSet<MapId> = mutableSetOf();
        private var FreshLevel: WeakReference<ClientLevel?> = WeakReference(null);

        @JvmStatic
        fun OnMapData(World: ClientLevel?, Id: MapId, HasColors: Boolean) {
            if (World !== FreshLevel.get()) {
                FreshLevel = WeakReference(World);
                FRESH.clear();
            }
            if (HasColors) FRESH.add(Id);
        }
    }

    class Marker(val X: Float, val Z: Float, val Yaw: Float) {
        fun Cell(): Int? {
            val Column: Int = X.roundToInt();
            val Row: Int = Z.roundToInt();
            return if (Column in 0 until DungeonMap.SIZE && Row in 0 until DungeonMap.SIZE) Row * DungeonMap.SIZE + Column else null;
        }
    }

    private var Id: MapId? = null;
    private var Colors: ByteArray = ByteArray(0);
    private var RoomSize: Int = 0;
    private var Left: Int = 0;
    private var Top: Int = 0;

    fun Read(Game: Minecraft, World: ClientLevel): List<Marker>? {
        Id = Game.player?.inventory?.getItem(MAP_SLOT)?.get(DataComponents.MAP_ID) ?: Id;
        val Known: MapId = Id ?: return null;
        if (World !== FreshLevel.get() || Known !in FRESH) return null;
        val Data: MapItemSavedData = World.getMapData(Known) ?: return null;
        Colors = Data.colors;
        if (RoomSize == 0 && !Calibrate()) return null;
        return Data.decorations.filter {
            Icon: MapDecoration -> Icon.type().value() != MapDecorationTypes.FRAME.value();
        }.map(::MarkerOf);
    }

    fun Ready(): Boolean {
        return RoomSize > 0;
    }

    fun Columns(): Int {
        return Count(Left);
    }

    fun Rows(): Int {
        return Count(Top);
    }

    fun TypeAt(Cell: Int): RoomType? {
        return RoomType.FromMap(Pixel(CellLeft(Cell), CellTop(Cell)));
    }

    fun StateAt(Cell: Int, Type: RoomType): RoomState {
        if (Type == RoomType.UNKNOWN) return RoomState.UNDISCOVERED;
        for (Offset: Int in 0 until RoomSize / 2) {
            val Color: Int = Pixel(CellLeft(Cell) + RoomSize / 2, CellTop(Cell) + RoomSize / 2 + Offset);
            if (Color == Type.MapColor) continue;
            if (Color == WHITE) return RoomState.CLEARED;
            if (Color == GREEN) return RoomState.COMPLETE;
            if (Color == RED) return RoomState.FAILED;
        }
        return RoomState.DISCOVERED;
    }

    fun Joined(Target: Door): Boolean {
        val Offset: Int = RoomSize + GAP / 2;
        val X: Int = CellLeft(Target.First) + if (Target.Sideways()) Offset else 0;
        val Y: Int = CellTop(Target.First) + if (Target.Sideways()) 0 else Offset;
        return Pixel(X, Y) != EMPTY;
    }

    fun DoorAt(Target: Door): DoorType? {
        val Across: Int = RoomSize + GAP / 2;
        val X: Int = CellLeft(Target.First) + if (Target.Sideways()) Across else RoomSize / 2;
        val Y: Int = CellTop(Target.First) + if (Target.Sideways()) RoomSize / 2 else Across;
        val Side: Int = if (Target.Sideways()) Pixel(X, Y - SIDE) else Pixel(X - SIDE, Y);
        if (Side != EMPTY) return null;
        return when (Pixel(X, Y)) {
            EMPTY -> null;
            BLACK -> DoorType.WITHER;
            RED -> DoorType.BLOOD;
            GREEN -> DoorType.ENTRANCE;
            else -> DoorType.NORMAL;
        };
    }

    private fun MarkerOf(Icon: MapDecoration): Marker {
        return Marker(ToCell((Icon.x() + PIXELS) / 2.0f, Left), ToCell((Icon.y() + PIXELS) / 2.0f, Top), Icon.rot() * TURN_STEP);
    }

    private fun ToCell(Position: Float, Start: Int): Float {
        return (Position - Start - RoomSize / 2.0f) / (RoomSize + GAP);
    }

    private fun Calibrate(): Boolean {
        var Length: Int = 0;
        for (Index: Int in 0..Colors.size) {
            val Green: Boolean = Index < Colors.size && Index % PIXELS != 0 && Colors[Index].toInt() == GREEN;
            if (Green) {
                Length++;
                continue;
            }
            if (Length in ROOM_SIZES) {
                val Start: Int = Index - Length;
                RoomSize = Length;
                Left = FirstCorner(Start % PIXELS);
                Top = FirstCorner(Start / PIXELS);
                return true;
            }
            Length = 0;
        }
        return false;
    }

    private fun FirstCorner(Position: Int): Int {
        val Pitch: Int = RoomSize + GAP;
        return if (Position % Pitch == 0) Pitch else Position % Pitch;
    }

    private fun Count(Start: Int): Int {
        return ((PIXELS - Start * 2 + GAP + (RoomSize + GAP) / 2) / (RoomSize + GAP)).coerceIn(1, DungeonMap.SIZE);
    }

    private fun CellLeft(Cell: Int): Int {
        return Left + Cell % DungeonMap.SIZE * (RoomSize + GAP);
    }

    private fun CellTop(Cell: Int): Int {
        return Top + Cell / DungeonMap.SIZE * (RoomSize + GAP);
    }

    private fun Pixel(X: Int, Y: Int): Int {
        if (X !in 0 until PIXELS || Y !in 0 until PIXELS) return EMPTY;
        return Colors.getOrNull(Y * PIXELS + X)?.toInt() ?: EMPTY;
    }
}
