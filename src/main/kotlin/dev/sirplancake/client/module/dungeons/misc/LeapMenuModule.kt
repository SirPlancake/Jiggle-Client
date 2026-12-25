package dev.sirplancake.client.module.dungeons.misc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.PlasmaUtil;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonParty;
import dev.sirplancake.client.util.hypixel.Terminals;
import dev.sirplancake.client.util.hypixel.map.DungeonTeam;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.lang.ref.WeakReference;
import kotlin.math.abs;

object LeapMenuModule : Module {
    private const val TITLE: String = "Spirit Leap";
    private const val BY_CLASS: String = "By Class";
    private const val BY_NAME: String = "By Name";
    private const val DEAD: String = "DEAD";
    private const val DEAD_LABEL: String = "Dead";
    private const val UNKNOWN: String = "Unknown";
    private const val SPARE_CLASS: String = "Tank";
    private const val COLUMNS: Int = 2;
    private const val PLACES: Int = 4;
    private const val NOBODY: Int = -1;
    private const val CARD_WIDTH: Int = 420;
    private const val CARD_HEIGHT: Int = 164;
    private const val CARD_SHARE: Float = 0.44f;
    private const val CENTER_GAP: Int = 14;
    private const val SLIDE: Int = 24;
    private const val TITLE_HEIGHT: Int = 48;
    private const val TITLE_SIZE: Float = 1.2f;
    private const val GAP: Int = 14;
    private const val HEADER_HEIGHT: Int = 40;
    private const val HEADER_RADIUS: Int = 6;
    private const val HEADER_FILL: Int = 0xFF1C1C21.toInt();
    private const val MARKER_WIDTH: Int = 4;
    private const val MARKER_HEIGHT: Int = 16;
    private const val MARKER_GAP: Int = 14;
    private const val FACE_INSET: Int = 12;
    private const val INSET: Int = 20;
    private const val LINE_GAP: Int = 10;
    private const val RADIUS: Int = 10;
    private const val NAME_SIZE: Float = 1.4f;
    private const val PLASMA_HOVER: Float = 0.5f;
    private const val OPEN_SECONDS: Float = 0.14f;
    private const val HOVER_RATE: Float = 24.0f;
    private const val CLICK_MILLIS: Long = 250L;
    private val MENUS: Set<String> = setOf(TITLE, "Teleport to Player");
    private val HOMES: List<String> = listOf("Archer", "Berserk", "Healer", "Mage");
    private val HEAD_NAME: Regex = Regex("^(?:\\[[^]]+] )?(\\w{1,16})$");
    private val CODES: Regex = Regex("§.");

    override val ID: String = "leap_menu";
    override val Name: String = "Leap Menu";
    override val Description: String = "Replaces the Spirit Leap menu with one big card per teammate. Click anywhere in their quarter of the screen.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override val Added: String = "1.0.4";
    override var Enabled: Boolean = false;
    private val Order: StringSetting = StringSetting("order", BY_CLASS);
    private val NumberKeys: BooleanSetting = BooleanSetting("number_keys", true);
    private val ShowRoom: BooleanSetting = BooleanSetting("show_room", true);
    private val ArcherColor: IntSetting = IntSetting("archer_color", 0xFFF97316.toInt());
    private val BerserkColor: IntSetting = IntSetting("berserk_color", 0xFFEF4444.toInt());
    private val HealerColor: IntSetting = IntSetting("healer_color", 0xFFEC4899.toInt());
    private val MageColor: IntSetting = IntSetting("mage_color", 0xFF38BDF8.toInt());
    private val TankColor: IntSetting = IntSetting("tank_color", 0xFF22C55E.toInt());
    override val Stored: List<Setting<*>> = listOf(Order, NumberKeys, ShowRoom, ArcherColor, BerserkColor, HealerColor, MageColor, TankColor);

    private class Mate(val Name: String, val Class: String?, val Slot: Int, val Head: ItemStack);

    private val LastClasses: MutableMap<String, String> = mutableMapOf();
    private val Hovers: FloatArray = FloatArray(PLACES);
    private var Shown: WeakReference<Screen?> = WeakReference(null);
    private var OpenedAt: Long = 0L;
    private var LastFrame: Long = 0L;
    private var ClickedAt: Long = 0L;

    override fun Register() {
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Options" to listOf(
            SettingRows.Choice("Order", Order, listOf(BY_CLASS, BY_NAME)),
            SettingRows.Toggle("Number Keys", NumberKeys),
            SettingRows.Toggle("Show Room", ShowRoom)
        ), "Colors" to listOf(
            SettingRows.Color("Archer", ArcherColor),
            SettingRows.Color("Berserk", BerserkColor),
            SettingRows.Color("Healer", HealerColor),
            SettingRows.Color("Mage", MageColor),
            SettingRows.Color("Tank", TankColor)
        ));
    }

    @JvmStatic
    fun Handles(Open: Screen): Boolean {
        if (!Enabled || Open !is AbstractContainerScreen<*> || Terminals.TitleOf(Open) !in MENUS) return false;
        return Dungeon.IsDungeon() && Mates(Open).any {
            Target: Mate? -> Target != null;
        };
    }

    @JvmStatic
    fun Draw(Open: Screen, Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (Open !is AbstractContainerScreen<*>) return;
        if (Open !== Shown.get()) {
            Shown = WeakReference(Open);
            OpenedAt = System.nanoTime();
            Hovers.fill(0.0f);
        }
        val Seconds: Float = AnimationUtil.SecondsSince(LastFrame).coerceAtMost(1.0f);
        LastFrame = System.nanoTime();
        val Opening: Float = AnimationUtil.EaseOutCubic(AnimationUtil.SecondsSince(OpenedAt) / OPEN_SECONDS);
        Graphics.fill(0, 0, Graphics.guiWidth(), Graphics.guiHeight(), RenderUtil.WithAlpha(ThemeUtil.OVERLAY, Opening));
        val Team: List<Mate?> = Mates(Open);
        val Aimed: Int = QuarterAt(MouseX.toDouble(), MouseY.toDouble());
        RenderUtil.BeginHighResolution(Graphics);
        DrawTitle(Graphics, Opening);
        for (Index: Int in Team.indices) {
            val Target: Mate = Team[Index] ?: continue;
            val Over: Boolean = Index == Aimed && Target.Class != DEAD;
            Hovers[Index] = AnimationUtil.Approach(Hovers[Index], if (Over) 1.0f else 0.0f, HOVER_RATE, Seconds);
            DrawCard(Graphics, Target, Index, Opening);
        }
        RenderUtil.EndHighResolution(Graphics);
    }

    private fun DrawTitle(Graphics: GuiGraphicsExtractor, Opening: Float) {
        val Game: Minecraft = Minecraft.getInstance();
        val Scale: Float = RenderUtil.TextScale() * TITLE_SIZE;
        val Width: Int = RenderUtil.TextWidth(TITLE, Scale) + RenderUtil.ScalePixels(INSET) * 2;
        val Height: Int = RenderUtil.ScalePixels(TITLE_HEIGHT);
        val Left: Int = (Game.window.width - Width) / 2;
        val Top: Int = Game.window.height / 2 - RenderUtil.ScalePixels(CENTER_GAP * 2 + CARD_HEIGHT) - Height - Slide(Opening);
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Width, Top + Height, RenderUtil.ScalePixels(RADIUS), RenderUtil.WithAlpha(ThemeUtil.BORDER, Opening), RenderUtil.WithAlpha(ThemeUtil.CARD, Opening));
        PlasmaUtil.CenteredText(Graphics, Game.font, TITLE, Game.window.width / 2.0f, Top + Height / 2.0f, Opening, Scale);
    }

    private fun DrawCard(Graphics: GuiGraphicsExtractor, Target: Mate, Index: Int, Opening: Float) {
        val Game: Minecraft = Minecraft.getInstance();
        val Hover: Float = Hovers[Index];
        val Width: Int = minOf(RenderUtil.ScalePixels(CARD_WIDTH), (Game.window.width * CARD_SHARE).toInt());
        val Height: Int = RenderUtil.ScalePixels(CARD_HEIGHT);
        val Distance: Int = RenderUtil.ScalePixels(CENTER_GAP) + Slide(Opening);
        val Left: Int = if (Index % COLUMNS == 0) Game.window.width / 2 - Distance - Width else Game.window.width / 2 + Distance;
        val Top: Int = if (Index < COLUMNS) Game.window.height / 2 - Distance - Height else Game.window.height / 2 + Distance;
        val Gap: Int = RenderUtil.ScalePixels(GAP);
        val HeaderBottom: Int = Top + Gap + RenderUtil.ScalePixels(HEADER_HEIGHT);
        val Radius: Int = RenderUtil.ScalePixels(RADIUS);
        val Border: Int = RenderUtil.WithAlpha(ARGB.srgbLerp(Hover, ThemeUtil.BORDER, ThemeUtil.RING), Opening);
        RenderUtil.RoundedFill(Graphics, Left - 1, Top - 1, Left + Width + 1, Top + Height + 1, Radius + 1, RenderUtil.WithAlpha(ThemeUtil.RING, Hover * Opening));
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Width, Top + Height, Radius, Border, RenderUtil.WithAlpha(ThemeUtil.CARD, Opening));
        DrawHeader(Graphics, Target, Index, Left + Gap, Top + Gap, Left + Width - Gap, HeaderBottom, Opening);
        DrawBody(Graphics, Target, Left + Gap, HeaderBottom + Gap, Left + Width - Gap, Top + Height - Gap, Hover, Opening);
    }

    private fun DrawHeader(Graphics: GuiGraphicsExtractor, Target: Mate, Index: Int, Left: Int, Top: Int, Right: Int, Bottom: Int, Opening: Float) {
        val Scale: Float = RenderUtil.TextScale();
        val Middle: Int = (Top + Bottom) / 2;
        val TextTop: Int = Middle - RenderUtil.TextHeight(Scale) / 2;
        val MarkerLeft: Int = Left + RenderUtil.ScalePixels(MARKER_GAP);
        val MarkerRight: Int = MarkerLeft + RenderUtil.ScalePixels(MARKER_WIDTH);
        val MarkerHeight: Int = RenderUtil.ScalePixels(MARKER_HEIGHT);
        val Accent: Int = RenderUtil.WithAlpha(ColorOf(Target.Class), Opening);
        val Class: String = if (Target.Class == DEAD) DEAD_LABEL else Target.Class ?: UNKNOWN;
        RenderUtil.RoundedBox(Graphics, Left, Top, Right, Bottom, RenderUtil.ScalePixels(HEADER_RADIUS), RenderUtil.WithAlpha(ThemeUtil.BORDER, Opening), RenderUtil.WithAlpha(HEADER_FILL, Opening));
        RenderUtil.RoundedFill(Graphics, MarkerLeft, Middle - MarkerHeight / 2, MarkerRight, Middle + MarkerHeight / 2, (MarkerRight - MarkerLeft) / 2, Accent);
        RenderUtil.Text(Graphics, Class, MarkerRight + RenderUtil.ScalePixels(MARKER_GAP), TextTop, Accent, Scale);
        if (!NumberKeys.Value) return;
        val Number: String = (Index + 1).toString();
        RenderUtil.Text(Graphics, Number, Right - RenderUtil.ScalePixels(MARKER_GAP) - RenderUtil.TextWidth(Number, Scale), TextTop, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opening), Scale);
    }

    private fun DrawBody(Graphics: GuiGraphicsExtractor, Target: Mate, Left: Int, Top: Int, Right: Int, Bottom: Int, Hover: Float, Opening: Float) {
        val Frame: Int = Bottom - Top;
        val Inset: Int = RenderUtil.ScalePixels(FACE_INSET);
        RenderUtil.RoundedBox(Graphics, Left, Top, Left + Frame, Bottom, RenderUtil.ScalePixels(HEADER_RADIUS), RenderUtil.WithAlpha(ThemeUtil.BORDER, Opening), RenderUtil.WithAlpha(ThemeUtil.SURFACE, Opening));
        DrawFace(Graphics, Target, Left + Inset, Top + Inset, Frame - Inset * 2);
        val TextLeft: Int = Left + Frame + RenderUtil.ScalePixels(INSET);
        val Space: Int = Right - TextLeft;
        val Small: Float = RenderUtil.TextScale();
        val Large: Float = Fit(Target.Name, Small * NAME_SIZE, Space);
        val Room: String? = if (ShowRoom.Value) DungeonTeam.RoomOf(Target.Name) else null;
        val LineGap: Int = RenderUtil.ScalePixels(LINE_GAP);
        val TextHeight: Int = RenderUtil.TextHeight(Large) + if (Room == null) 0 else LineGap + RenderUtil.TextHeight(Small);
        val NameTop: Int = (Top + Bottom - TextHeight) / 2;
        val TextFont: Font = Minecraft.getInstance().font;
        val NameColor: Int = if (Target.Class == DEAD) ThemeUtil.MUTED_FOREGROUND else ThemeUtil.FOREGROUND;
        if (Hover < PLASMA_HOVER) RenderUtil.Text(Graphics, Target.Name, TextLeft, NameTop, RenderUtil.WithAlpha(NameColor, Opening), Large);
        else PlasmaUtil.CenteredText(Graphics, TextFont, Target.Name, TextLeft + (TextFont.width(Target.Name) - 1) * Large / 2.0f, NameTop + RenderUtil.TextHeight(Large) / 2.0f, Opening, Large);
        if (Room != null) RenderUtil.Text(Graphics, Room, TextLeft, NameTop + RenderUtil.TextHeight(Large) + LineGap, RenderUtil.WithAlpha(ThemeUtil.MUTED_FOREGROUND, Opening), Fit(Room, Small, Space));
    }

    private fun Slide(Opening: Float): Int {
        return (RenderUtil.ScalePixels(SLIDE) * (1.0f - Opening)).toInt();
    }

    private fun Fit(Label: String, Scale: Float, Room: Int): Float {
        return minOf(Scale, Scale * Room / RenderUtil.TextWidth(Label, Scale).coerceAtLeast(1));
    }

    private fun DrawFace(Graphics: GuiGraphicsExtractor, Target: Mate, Left: Int, Top: Int, Size: Int) {
        val Skin: PlayerSkin? = Minecraft.getInstance().connection?.getPlayerInfo(Target.Name)?.skin;
        if (Skin == null) RenderUtil.Item(Graphics, Target.Head, Left, Top, Size, 1.0f) else PlayerFaceExtractor.extractRenderState(Graphics, Skin, Left, Top, Size);
    }

    @JvmStatic
    fun Click(Open: Screen, MouseX: Double, MouseY: Double) {
        Leap(Open, QuarterAt(MouseX, MouseY));
    }

    @JvmStatic
    fun Press(Open: Screen, Key: Int): Boolean {
        val Index: Int = Key - InputConstants.KEY_1;
        if (!NumberKeys.Value || Index !in 0 until PLACES) return false;
        Leap(Open, Index);
        return true;
    }

    private fun Leap(Open: Screen, Index: Int) {
        if (Open !is AbstractContainerScreen<*>) return;
        val Target: Mate = Mates(Open).getOrNull(Index) ?: return;
        val Game: Minecraft = Minecraft.getInstance();
        val Mode: MultiPlayerGameMode = Game.gameMode ?: return;
        val Self: LocalPlayer = Game.player ?: return;
        val Now: Long = System.currentTimeMillis();
        if (Target.Class == DEAD || Now - ClickedAt < CLICK_MILLIS) return;
        ClickedAt = Now;
        Mode.handleContainerInput(Open.menu.containerId, Target.Slot, Terminals.LEFT_BUTTON, ContainerInput.PICKUP, Self);
    }

    private fun Mates(Open: AbstractContainerScreen<*>): List<Mate?> {
        val Menu: AbstractContainerMenu = Open.menu;
        val Found: List<Mate> = (0 until Terminals.ContainerSize(Menu)).mapNotNull {
            Slot: Int -> MateAt(Menu.getSlot(Slot).item, Slot);
        }.sortedBy {
            Target: Mate -> Target.Name.lowercase();
        }.take(PLACES);
        val Corners: Array<Mate?> = arrayOfNulls(PLACES);
        val Waiting: List<Mate> = if (Order.Value == BY_NAME) Found else Found.filterNot {
            Target: Mate -> TakeCorner(Corners, Target);
        };
        for (Target: Mate in Waiting) Corners[Corners.indexOf(null)] = Target;
        return Corners.toList();
    }

    private fun TakeCorner(Corners: Array<Mate?>, Target: Mate): Boolean {
        val Corner: Int = CornerOf(LastClasses[Target.Name]);
        if (Corner == NOBODY || Corners[Corner] != null) return false;
        Corners[Corner] = Target;
        return true;
    }

    private fun CornerOf(Class: String?): Int {
        if (Class != SPARE_CLASS) return HOMES.indexOf(Class);
        val Self: String = Minecraft.getInstance().player?.gameProfile?.name ?: return NOBODY;
        ClassOf(Self);
        return HOMES.indexOf(LastClasses[Self]);
    }

    private fun ClassOf(Name: String): String? {
        val Class: String? = DungeonParty.ClassOf(Name);
        if (Class != null && Class != DEAD) LastClasses[Name] = Class;
        return Class;
    }

    private fun MateAt(Stack: ItemStack, Slot: Int): Mate? {
        if (!Stack.`is`(Items.PLAYER_HEAD)) return null;
        val Name: String = HEAD_NAME.find(Stack.hoverName.string.replace(CODES, "").trim())?.groupValues?.get(1) ?: return null;
        return Mate(Name, ClassOf(Name), Slot, Stack);
    }

    private fun QuarterAt(MouseX: Double, MouseY: Double): Int {
        val Game: Minecraft = Minecraft.getInstance();
        val X: Int = RenderUtil.ToRealPixels(MouseX) - Game.window.width / 2;
        val Y: Int = RenderUtil.ToRealPixels(MouseY) - Game.window.height / 2;
        val Safe: Int = RenderUtil.ScalePixels(CENTER_GAP);
        if (abs(X) < Safe && abs(Y) < Safe) return NOBODY;
        return (if (X < 0) 0 else 1) + if (Y < 0) 0 else COLUMNS;
    }

    private fun ColorOf(Class: String?): Int {
        return when (Class) {
            "Archer" -> ArcherColor.Value;
            "Berserk" -> BerserkColor.Value;
            "Healer" -> HealerColor.Value;
            "Mage" -> MageColor.Value;
            "Tank" -> TankColor.Value;
            else -> ThemeUtil.MUTED_FOREGROUND;
        };
    }
}