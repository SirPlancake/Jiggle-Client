package dev.sirplancake.client.hud;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.module.dungeons.misc.DungeonMapModule;
import dev.sirplancake.client.screen.GUIEditScreen;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.map.Door;
import dev.sirplancake.client.util.hypixel.map.DoorType;
import dev.sirplancake.client.util.hypixel.map.DungeonMap;
import dev.sirplancake.client.util.hypixel.map.DungeonTeam;
import dev.sirplancake.client.util.hypixel.map.MapPicture;
import dev.sirplancake.client.util.hypixel.map.MapSample;
import dev.sirplancake.client.util.hypixel.map.PaperMap;
import dev.sirplancake.client.util.hypixel.map.Room;
import dev.sirplancake.client.util.hypixel.map.RoomInfo;
import dev.sirplancake.client.util.hypixel.map.RoomState;
import dev.sirplancake.client.util.hypixel.map.RoomType;
import dev.sirplancake.client.version.Textures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.PlayerSkin;
import kotlin.math.abs;
import kotlin.math.roundToInt;

object DungeonMapHUD : HUDElement {
    private const val PERCENT: Float = 100.0f;
    private const val BASE: Float = 1.35f;
    private const val ROOM_SIZE: Int = 34;
    private const val GAP_SIZE: Int = 5;
    private const val PADDING: Int = 8;
    private const val RADIUS: Int = 8;
    private const val ROOM_RADIUS: Int = 4;
    private const val DOOR_SIZE: Int = 8;
    private const val START_X: Double = 0.0099;
    private const val START_Y: Double = 0.0188;
    private const val ROUTE_WIDTH: Int = 3;
    private const val HEAD_SIZE: Int = 10;
    private const val HEAD_RADIUS: Int = 2;
    private const val LABEL_MARGIN: Int = 1;
    private const val LABEL_SCALE: Float = 0.68f;
    private const val LABEL_SHRINK: Float = 0.8f;
    private const val UNSEEN: Float = 0.35f;
    private const val FADE_RATE: Float = 8.0f;
    private const val ARROW_SIZE: Int = 19;
    private const val SEPARATOR: Int = 0xFF36363B.toInt();
    private const val UNSEEN_TEXT: Int = 0xFFC9C9D1.toInt();
    private const val HALF_TURN: Float = 180.0f;
    private const val OUTLINE: Int = 0xFF09090B.toInt();
    private const val WITHER_DOOR: Int = 0xFF52525B.toInt();
    private const val BLOOD_DOOR: Int = 0xFF991B1B.toInt();
    private const val SELF: Int = 0xFF22C55E.toInt();
    private const val TEAMMATE: Int = 0xFF22D3EE.toInt();
    private const val TICK: String = "✔";
    private const val CROSS: String = "✖";
    private const val UNKNOWN: String = "?";
    private val ARROW: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/arrow.png");
    private val ARROW_OUTLINE: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/arrow-outline.png");
    private val UNNAMED: Set<RoomType> = setOf(RoomType.ENTRANCE, RoomType.FAIRY, RoomType.BLOOD);
    private val PLAIN: Set<RoomType> = setOf(RoomType.NORMAL, RoomType.RARE);
    private val COLORED_DOORS: Set<RoomType> = setOf(RoomType.PUZZLE, RoomType.TRAP, RoomType.CHAMPION, RoomType.BLOOD);
    private val Fades: FloatArray = FloatArray(DungeonMap.CELLS);
    private var LastFrame: Long = System.nanoTime();

    private class Spot(val CenterX: Float, val CenterY: Float, val Width: Int, val Height: Int);

    private class TextLine(val Text: String, val Color: Int);

    override val ID: String = "dungeon_map";
    override val Label: String = "Dungeon Map";
    override var X: Double = START_X;
    override var Y: Double = START_Y;
    override var Size: Int = 90;

    override fun Visible(): Boolean {
        return DungeonMapModule.Enabled && Dungeon.IsClearing();
    }

    private fun Untouched(): Boolean {
        return X == START_X && Y == START_Y;
    }

    override fun Left(): Int {
        return if (Untouched()) RenderUtil.ScalePixels(PanelHUD.MARGIN) else super.Left();
    }

    override fun Top(): Int {
        return if (Untouched()) RenderUtil.ScalePixels(PanelHUD.MARGIN) else super.Top();
    }

    fun Live(): Boolean {
        return Visible() && Minecraft.getInstance().gui.screen() !is GUIEditScreen;
    }

    override fun Bounds(): IntArray {
        return Bounds(if (Live()) DungeonMap.Picture else MapSample.PICTURE);
    }

    fun FullBounds(): IntArray {
        return Bounds(MapSample.PICTURE);
    }

    private fun Bounds(Picture: MapPicture): IntArray {
        return intArrayOf(Span(Picture.Columns) + Pad() * 2, Span(Picture.Rows) + Pad() * 2 + CardHeight(Picture));
    }

    override fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        val Picture: MapPicture = DungeonMap.Picture;
        FadeRooms(Picture, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
        DrawMap(Graphics, Left, Top, Picture);
        for (Mate: DungeonTeam.Member in DungeonTeam.Frame(Minecraft.getInstance())) DrawPlayer(Graphics, Left + Pad(), Top + Pad(), Mate, Picture);
        if (DungeonMapModule.ScoreCard.Value) DrawCard(Graphics, Left, Top, Picture, true);
    }

    override fun Preview(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        val Picture: MapPicture = MapSample.PICTURE;
        for (Target: Room in Picture.Rooms) Fades[Target.Cells.first()] = Goal(Target);
        DrawMap(Graphics, Left, Top, Picture);
        if (DungeonMapModule.ScoreCard.Value) DrawCard(Graphics, Left, Top, Picture, false);
    }

    private fun DrawCard(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Picture: MapPicture, Live: Boolean) {
        val LineTop: Int = Top + Pad() * 2 + Span(Picture.Rows);
        val Width: Int = Span(Picture.Columns) + Pad() * 2;
        Graphics.fill(Left + 1, LineTop, Left + Width - 1, LineTop + Scaled(1), SEPARATOR);
        ScoreCard.Draw(Graphics, Left + Pad(), LineTop + Scaled(1) + Pad(), Span(Picture.Columns), Live);
    }

    private fun DrawMap(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Picture: MapPicture) {
        DrawPanel(Graphics, Left, Top);
        Graphics.pose().pushMatrix();
        Graphics.pose().translate((Left + Pad()).toFloat(), (Top + Pad()).toFloat());
        for (Target: Room in Picture.Rooms) DrawRoom(Graphics, Target);
        for (Target: Door in Picture.Doors) DrawDoor(Graphics, Target, Picture);
        if (DungeonMapModule.BloodRoute.Value && !RouteDone(Picture)) DrawRoute(Graphics, Picture.Route);
        for (Target: Room in Picture.Rooms) DrawLabel(Graphics, Target);
        Graphics.pose().popMatrix();
    }

    private fun RouteDone(Picture: MapPicture): Boolean {
        if (!DungeonMapModule.HideRoute.Value) return false;
        return Picture.Rooms.any {
            Target: Room -> Target.Type == RoomType.BLOOD && Target.State != RoomState.UNDISCOVERED;
        };
    }

    private fun FadeRooms(Picture: MapPicture, Seconds: Float) {
        for (Target: Room in Picture.Rooms) {
            val Cell: Int = Target.Cells.first();
            Fades[Cell] = AnimationUtil.Approach(Fades[Cell], Goal(Target), FADE_RATE, Seconds);
        }
    }

    private fun Goal(Target: Room): Float {
        return if (Target.State == RoomState.UNDISCOVERED) UNSEEN else 1.0f;
    }

    private fun Fade(Target: Room): Float {
        return Fades[Target.Cells.first()];
    }

    private fun DrawPanel(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        if (!DungeonMapModule.Background.Value) return;
        val Opacity: Float = DungeonMapModule.Opacity.Value / PERCENT;
        val Fill: Int = RenderUtil.WithAlpha(ThemeUtil.CARD, Opacity);
        val Edge: Int = if (DungeonMapModule.Border.Value) RenderUtil.WithAlpha(ThemeUtil.BORDER, Opacity) else Fill;
        val Bounds: IntArray = Bounds();
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Bounds[0], Top + Bounds[1], Scaled(RADIUS), Edge, Fill);
    }

    private fun DrawRoom(Graphics: GuiGraphicsExtractor, Target: Room) {
        val Color: Int = ARGB.srgbLerp(Fade(Target), ThemeUtil.CARD, Target.Type.Color);
        val Owned: Set<Int> = Target.Cells.toSet();
        for (Cell: Int in Target.Cells) {
            val Left: Int = CellLeft(Cell);
            val Top: Int = CellTop(Cell);
            val Beside: Boolean = Cell % DungeonMap.SIZE < DungeonMap.SIZE - 1 && Cell + 1 in Owned;
            val Below: Boolean = Cell + DungeonMap.SIZE in Owned;
            RenderUtil.RoundedFill(Graphics, Left, Top, Left + RoomPixels(), Top + RoomPixels(), Scaled(ROOM_RADIUS), Color);
            if (Beside) Graphics.fill(Left + RoomPixels() / 2, Top, Left + Pitch() + RoomPixels() / 2, Top + RoomPixels(), Color);
            if (Below) Graphics.fill(Left, Top + RoomPixels() / 2, Left + RoomPixels(), Top + Pitch() + RoomPixels() / 2, Color);
            if (Beside && Below && Cell + DungeonMap.SIZE + 1 in Owned) Graphics.fill(Left + RoomPixels() / 2, Top + RoomPixels() / 2, Left + Pitch() + RoomPixels() / 2, Top + Pitch() + RoomPixels() / 2, Color);
        }
    }

    private fun DrawDoor(Graphics: GuiGraphicsExtractor, Target: Door, Picture: MapPicture) {
        val First: Room? = RoomAt(Picture, Target.First);
        val Second: Room? = RoomAt(Picture, Target.Second);
        if (Target.Type == null || First === Second) return;
        val Wide: Int = Scaled(DOOR_SIZE);
        val Inset: Int = (RoomPixels() - Wide) / 2;
        val Left: Int = CellLeft(Target.First) + if (Target.Sideways()) RoomPixels() else Inset;
        val Top: Int = CellTop(Target.First) + if (Target.Sideways()) Inset else RoomPixels();
        val Right: Int = Left + if (Target.Sideways()) GapPixels() else Wide;
        val Bottom: Int = Top + if (Target.Sideways()) Wide else GapPixels();
        val Shown: Float = maxOf(UNSEEN, minOf(First?.let(::Fade) ?: UNSEEN, Second?.let(::Fade) ?: UNSEEN));
        Graphics.fill(Left, Top, Right, Bottom, ARGB.srgbLerp(if (Target.IsKey() && !Target.Opened) 1.0f else Shown, ThemeUtil.CARD, DoorColor(Target, First, Second)));
    }

    private fun DoorColor(Target: Door, First: Room?, Second: Room?): Int {
        if (Target.Type == DoorType.BLOOD) return BLOOD_DOOR;
        if (Target.Type == DoorType.WITHER && !Target.Opened) return WITHER_DOOR;
        return listOfNotNull(First, Second).firstOrNull {
            Side: Room -> Side.Type in COLORED_DOORS;
        }?.Type?.Color ?: RoomType.NORMAL.Color;
    }

    private fun DrawRoute(Graphics: GuiGraphicsExtractor, Route: List<Int>) {
        val Half: Int = maxOf(1, Scaled(ROUTE_WIDTH) / 2);
        val Color: Int = DungeonMapModule.RouteColor.Value;
        Route.zipWithNext().forEach {
            (From: Int, Into: Int) ->
            val Start: Int = minOf(From, Into);
            val End: Int = maxOf(From, Into);
            val Middle: Int = RoomPixels() / 2;
            Graphics.fill(CellLeft(Start) + Middle - Half, CellTop(Start) + Middle - Half, CellLeft(End) + Middle + Half, CellTop(End) + Middle + Half, Color);
        };
    }

    private fun DrawLabel(Graphics: GuiGraphicsExtractor, Target: Room) {
        val Place: Spot = SpotOf(Target);
        val Text: Font = Minecraft.getInstance().font;
        val Base: Float = RenderUtil.TextScale() * LABEL_SCALE * BASE * Size / PERCENT;
        val Margin: Int = Scaled(LABEL_MARGIN) * 2;
        val Lines: List<TextLine> = LabelLines(Text, Target, Base, Place.Width - Margin);
        if (Lines.isEmpty()) return;
        val Widest: Int = Lines.maxOf {
            Line: TextLine -> RenderUtil.TextWidth(Line.Text, Base);
        };
        val Tall: Int = Lines.size * (RenderUtil.TextHeight(Base) + Scaled(1));
        val Fitting: Float = minOf(Base, Base * (Place.Width - Margin) / maxOf(1, Widest), Base * (Place.Height - Margin) / maxOf(1, Tall));
        val Scale: Float = maxOf(Fitting, minOf(Base * LABEL_SHRINK, Base * (Place.Width + GapPixels()) / maxOf(1, Widest)));
        val Step: Int = RenderUtil.TextHeight(Scale) + maxOf(1, (Scaled(1) * Scale / Base).roundToInt());
        val Top: Int = (Place.CenterY - Lines.size * Step / 2.0f).roundToInt();
        Lines.forEachIndexed {
            Index: Int, Line: TextLine ->
            val Left: Int = (Place.CenterX - RenderUtil.TextWidth(Line.Text, Scale) / 2.0f).roundToInt();
            DrawOutlined(Graphics, Line, Left, Top + Index * Step, Scale);
        };
    }

    private fun DrawOutlined(Graphics: GuiGraphicsExtractor, Line: TextLine, Left: Int, Top: Int, Scale: Float) {
        for (OffsetX: Int in -1..1) for (OffsetY: Int in -1..1) if (OffsetX != 0 || OffsetY != 0) RenderUtil.Text(Graphics, Line.Text, Left + OffsetX * Scaled(1), Top + OffsetY * Scaled(1), OUTLINE, Scale);
        RenderUtil.Text(Graphics, Line.Text, Left, Top, Line.Color, Scale);
    }

    private fun LabelLines(Text: Font, Target: Room, Scale: Float, Width: Int): List<TextLine> {
        val Color: Int = TextColor(Target);
        if (Target.Type == RoomType.UNKNOWN) return listOf(TextLine(UNKNOWN, Color));
        val Info: RoomInfo? = Target.Info;
        val Mode: String = DungeonMapModule.Names.Value;
        val Named: Boolean = Mode == DungeonMapModule.ALL || (Mode != DungeonMapModule.OFF && Target.Type !in PLAIN);
        val Lines: List<String> = if (Info != null && Named && Target.Type !in UNNAMED) Wrap(Text, Info.Name, Scale, Width) else listOf();
        return (Lines + listOf(Status(Target, Info)).filter(String::isNotEmpty)).map {
            Line: String -> TextLine(Line, Color);
        };
    }

    private fun Status(Target: Room, Info: RoomInfo?): String {
        val Secrets: String? = if (Info != null && Info.Secrets > 0) DungeonMap.SecretsFound(Target, Info) + "/" + Info.Secrets else null;
        val Mark: String? = when (Target.State) {
            RoomState.CLEARED, RoomState.COMPLETE -> TICK;
            RoomState.FAILED -> CROSS;
            else -> null;
        };
        return listOfNotNull(Secrets, Mark).joinToString(" ");
    }

    private fun Wrap(Text: Font, Name: String, Scale: Float, Width: Int): List<String> {
        val Lines: MutableList<String> = mutableListOf();
        for (Word: String in Name.split(" ")) {
            val Joined: String = if (Lines.isEmpty()) Word else Lines.last() + " " + Word;
            if (Lines.isNotEmpty() && Text.width(Joined) * Scale <= Width) Lines[Lines.lastIndex] = Joined else Lines.add(Word);
        }
        return Lines;
    }

    private fun DrawPlayer(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Mate: DungeonTeam.Member, Picture: MapPicture) {
        val Place: PaperMap.Marker = Mate.Shown ?: return;
        val Skin: PlayerSkin? = Mate.Skin;
        val CenterX: Float = (Place.X * Pitch() + RoomPixels() / 2.0f).coerceIn(0.0f, Span(Picture.Columns).toFloat());
        val CenterY: Float = (Place.Z * Pitch() + RoomPixels() / 2.0f).coerceIn(0.0f, Span(Picture.Rows).toFloat());
        if (DungeonMapModule.Heads.Value && !Mate.Self && Skin != null) {
            DrawHead(Graphics, Skin, (Left + CenterX).roundToInt(), (Top + CenterY).roundToInt());
            return;
        }
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Left + CenterX, Top + CenterY);
        Graphics.pose().rotate(Math.toRadians((Place.Yaw + HALF_TURN).toDouble()).toFloat());
        DrawArrow(Graphics, if (Mate.Self) SELF else TEAMMATE);
        Graphics.pose().popMatrix();
    }

    private fun DrawHead(Graphics: GuiGraphicsExtractor, Skin: PlayerSkin, CenterX: Int, CenterY: Int) {
        val Extent: Int = Scaled(HEAD_SIZE);
        val Frame: Int = Scaled(1);
        val Left: Int = CenterX - Extent / 2;
        val Top: Int = CenterY - Extent / 2;
        RenderUtil.RoundedFill(Graphics, Left - Frame, Top - Frame, Left + Extent + Frame, Top + Extent + Frame, Scaled(HEAD_RADIUS), TEAMMATE);
        PlayerFaceExtractor.extractRenderState(Graphics, Skin, Left, Top, Extent);
    }

    private fun DrawArrow(Graphics: GuiGraphicsExtractor, Color: Int) {
        val Extent: Int = Scaled(ARROW_SIZE);
        Graphics.pose().translate(-Extent / 2.0f, -Extent / 2.0f);
        Textures.Draw(Graphics, ARROW_OUTLINE, 0, 0, 0.0f, 0.0f, Extent, Extent, Extent, Extent, OUTLINE);
        Textures.Draw(Graphics, ARROW, 0, 0, 0.0f, 0.0f, Extent, Extent, Extent, Extent, Color);
    }

    private fun SpotOf(Target: Room): Spot {
        val Left: Int = Target.Cells.minOf(::CellLeft);
        val Right: Int = Target.Cells.maxOf(::CellLeft) + RoomPixels();
        val Top: Int = Target.Cells.minOf(::CellTop);
        val Bottom: Int = Target.Cells.maxOf(::CellTop) + RoomPixels();
        val Columns: Int = (Right - Left + GapPixels()) / Pitch();
        val Rows: Int = (Bottom - Top + GapPixels()) / Pitch();
        if (Columns * Rows == Target.Cells.size) return Spot((Left + Right) / 2.0f, (Top + Bottom) / 2.0f, Right - Left, Bottom - Top);
        val Corner: Int = Target.Cells.maxBy {
            Cell: Int -> Links(Target, Cell);
        };
        return Spot(CellLeft(Corner) + RoomPixels() / 2.0f, CellTop(Corner) + RoomPixels() / 2.0f, RoomPixels(), RoomPixels());
    }

    private fun Links(Target: Room, Cell: Int): Int {
        return Target.Cells.count {
            Other: Int -> Other != Cell && abs(Other % DungeonMap.SIZE - Cell % DungeonMap.SIZE) + abs(Other / DungeonMap.SIZE - Cell / DungeonMap.SIZE) == 1;
        };
    }

    private fun RoomAt(Picture: MapPicture, Cell: Int): Room? {
        return Picture.Rooms.firstOrNull {
            Target: Room -> Cell in Target.Cells;
        };
    }

    private fun TextColor(Target: Room): Int {
        return when {
            Target.State == RoomState.COMPLETE -> ThemeUtil.LATEST;
            Target.State == RoomState.FAILED -> ThemeUtil.OUTDATED;
            Target.State == RoomState.UNDISCOVERED -> UNSEEN_TEXT;
            else -> ThemeUtil.FOREGROUND;
        };
    }

    private fun CardHeight(Picture: MapPicture): Int {
        if (!DungeonMapModule.ScoreCard.Value) return 0;
        return ScoreCard.Height(Span(Picture.Columns), Live()) + Scaled(1) + Pad() * 2;
    }

    private fun CellLeft(Cell: Int): Int {
        return Cell % DungeonMap.SIZE * Pitch();
    }

    private fun CellTop(Cell: Int): Int {
        return Cell / DungeonMap.SIZE * Pitch();
    }

    private fun Span(Count: Int): Int {
        return Count * Pitch() - GapPixels();
    }

    private fun Pitch(): Int {
        return RoomPixels() + GapPixels();
    }

    private fun RoomPixels(): Int {
        return Scaled(ROOM_SIZE);
    }

    private fun GapPixels(): Int {
        return Scaled(GAP_SIZE);
    }

    private fun Pad(): Int {
        return Scaled(PADDING);
    }

    private fun Scaled(Value: Int): Int {
        return maxOf(1, (Value * RenderUtil.TextScale() / 2.0f * BASE * Size / PERCENT).roundToInt());
    }
}
