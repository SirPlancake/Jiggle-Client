package dev.sirplancake.client.util.hypixel;

import com.mojang.blaze3d.platform.InputConstants;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import java.lang.ref.WeakReference;
import java.util.Locale;

object Terminals {
    enum class Kind {
        NONE,
        PANES,
        NUMBERS,
        SAME_COLOR,
        MELODY,
        LETTER,
        COLOR
    }

    class Click(val Slot: Int, val Button: Int, val Clicks: Int = 1);

    const val LEFT_BUTTON: Int = 0;
    const val RIGHT_BUTTON: Int = 1;
    const val MIDDLE_BUTTON: Int = 2;
    const val ROW: Int = 9;
    const val BORDER_PANE: String = "black_stained_glass_pane";
    private const val MELODY_BUTTON_COLUMN: Int = 7;
    private const val PLAYER_SLOTS: Int = 36;
    private const val RED_PANE: String = "red_stained_glass_pane";
    private const val DONE_PANE: String = "lime_stained_glass_pane";
    private const val PANE_SUFFIX: String = "_stained_glass_pane";
    private const val HINT_DONE_PANE: String = "green_stained_glass_pane";
    private const val LOST_CLICK_MILLIS: Long = 1000L;
    private const val LETTER_PREFIX: String = "what starts with";
    private const val COLOR_PREFIX: String = "select all the";
    private const val LOOKALIKES: String = "аеорсухіјѕԁһӏАВЕКМНОРСТХУІЈЅαοικνρτυχΑΒΕΖΗΙΚΜΝΟΡΤΥΧ";
    private const val LATIN: String = "aeopcyxijsdhlABEKMHOPCTXYIJSaoikvptuxABEZHIKMNOPTYX";
    private val HINT_PANES: Set<String> = setOf("yellow_stained_glass_pane", "orange_stained_glass_pane", "green_stained_glass_pane");
    private val MELODY_TARGETS: Set<String> = setOf("purple_stained_glass_pane", "magenta_stained_glass_pane");
    private val MELODY_CURSORS: Set<String> = setOf("lime_stained_glass_pane", "green_stained_glass_pane");
    private val MELODY_BUTTONS: Set<String> = setOf("lime_terracotta", "green_terracotta");
    private val COLORS: List<String> = listOf("light_blue", "light_gray", "orange", "magenta", "yellow", "lime", "pink", "gray", "cyan", "purple", "blue", "brown", "green", "red", "black", "white");
    private val CYCLE: List<String> = listOf("red", "orange", "yellow", "green", "blue");
    private val COLOR_ALIASES: Map<String, String> = mapOf("silver" to "light_gray", "light_grey" to "light_gray", "grey" to "gray");
    private val DYE_COLORS: Map<String, String> = mapOf("ink_sac" to "black", "bone_meal" to "white", "cocoa_beans" to "brown", "lapis_lazuli" to "blue");
    private var NumbersMenu: WeakReference<AbstractContainerMenu> = WeakReference(null);
    private var NumbersDone: Int = 0;
    private val NumberClicks: MutableMap<Int, Pair<String, Int>> = mutableMapOf();
    private var GlintMenu: WeakReference<AbstractContainerMenu> = WeakReference(null);
    private val GlintClicks: MutableSet<Int> = mutableSetOf();
    private var MarkedSlots: Set<Int> = setOf();
    private var LastOpenAt: Long = 0L;
    val PREDICTOR: Predictor = Predictor();

    fun Allowed(): Boolean {
        return Dungeon.IsDungeon();
    }

    fun KindOf(Open: Screen?): Kind {
        if (Open !is AbstractContainerScreen<*>) return Kind.NONE;
        return Detect(TitleOf(Open));
    }

    fun TitleOf(Open: Screen): String {
        return (ChatFormatting.stripFormatting(Open.title.string) ?: "").trim();
    }

    fun Detect(Title: String): Kind {
        val Lower: String = Normalize(Title);
        return when {
            Lower.contains("correct all the panes") -> Kind.PANES;
            Lower.contains("click in order") -> Kind.NUMBERS;
            Lower.contains("change all to same color") -> Kind.SAME_COLOR;
            Lower.contains("click the button on time") -> Kind.MELODY;
            Lower.contains(LETTER_PREFIX) -> Kind.LETTER;
            Lower.contains(COLOR_PREFIX) -> Kind.COLOR;
            else -> Kind.NONE;
        };
    }

    fun Send(Mode: MultiPlayerGameMode, Self: LocalPlayer, Menu: AbstractContainerMenu, Type: Kind, Slot: Int, Button: Int) {
        if (Type == Kind.SAME_COLOR) {
            Minecraft.getInstance().connection?.send(ServerboundContainerClickPacket(Menu.containerId, Menu.stateId, Slot.toShort(), Button.toByte(), ContainerInput.PICKUP, Int2ObjectOpenHashMap(), HashedStack.EMPTY));
            return;
        }
        Mode.handleContainerInput(Menu.containerId, Slot, MIDDLE_BUTTON, ContainerInput.CLONE, Self);
    }

    fun Answers(Menu: AbstractContainerMenu, Type: Kind, Title: String, Sent: Map<Int, Int> = mapOf()): List<Click> {
        val Slots: List<Int> = (0 until ContainerSize(Menu)).filter {
            Slot: Int -> Slot !in Sent;
        };
        return when (Type) {
            Kind.PANES -> Slots.filter {
                Slot: Int -> Path(Menu.getSlot(Slot).item) == RED_PANE;
            }.map {
                Slot: Int -> Click(Slot, LEFT_BUTTON);
            };
            Kind.NUMBERS -> NumberOrder(Menu, Sent.keys).take(1).map {
                Slot: Int -> Click(Slot, LEFT_BUTTON);
            };
            Kind.SAME_COLOR -> SameColor(Menu).filter {
                Each: Click -> Each.Clicks > (Sent[Each.Slot] ?: 0);
            }.map {
                Each: Click -> Click(Each.Slot, Each.Button, Each.Clicks - (Sent[Each.Slot] ?: 0));
            };
            Kind.LETTER, Kind.COLOR -> OpenSlots(Menu, Targets(Menu, Type, Title)).filter {
                Slot: Int -> Slot !in Sent;
            }.sortedBy {
                Slot: Int -> GlintsAlone(Menu.getSlot(Slot).item);
            }.map {
                Slot: Int -> Click(Slot, LEFT_BUTTON);
            };
            else -> listOf();
        };
    }

    fun HasHole(Menu: AbstractContainerMenu): Boolean {
        val Size: Int = ContainerSize(Menu);
        val Filled: Int = (0 until Size).count {
            Slot: Int -> !Menu.getSlot(Slot).item.isEmpty;
        };
        return Filled > 0 && Filled < Size;
    }

    fun ItemClicked(Menu: AbstractContainerMenu, Slot: Int) {
        if (GlintsAlone(Menu.getSlot(Slot).item)) GlintClicks.add(Slot);
    }

    fun NumberClicked(Menu: AbstractContainerMenu, Slot: Int) {
        NumbersDone(Menu);
        val Stack: ItemStack = Menu.getSlot(Slot).item;
        NumberClicks[Slot] = Pair(Signature(Stack), Stack.count);
    }

    private fun NumbersDone(Menu: AbstractContainerMenu): Int {
        if (NumbersMenu.get() !== Menu) {
            NumbersMenu = WeakReference(Menu);
            NumbersDone = 0;
            NumberClicks.clear();
        }
        NumberClicks.entries.removeIf {
            Each: MutableMap.MutableEntry<Int, Pair<String, Int>> ->
            val Answered: Boolean = Each.key >= Menu.slots.size || (!Menu.getSlot(Each.key).item.isEmpty && Signature(Menu.getSlot(Each.key).item) != Each.value.first);
            if (Answered) NumbersDone = maxOf(NumbersDone, Each.value.second);
            Answered;
        };
        return NumbersDone;
    }

    fun NumberOrder(Menu: AbstractContainerMenu, Skip: Set<Int> = setOf()): List<Int> {
        val Rows: Int = ContainerSize(Menu) / ROW;
        val Numbers: List<Int> = (0 until ContainerSize(Menu)).filter {
            Slot: Int ->
            val Item: String = Path(Menu.getSlot(Slot).item);
            Slot % ROW in 1 until ROW - 1 && Slot / ROW in 1 until Rows - 1 && Item.endsWith(PANE_SUFFIX) && Item != BORDER_PANE;
        };
        val Done: Int = NumbersDone(Menu);
        val Hinted: Boolean = Numbers.any {
            Slot: Int -> Path(Menu.getSlot(Slot).item) in HINT_PANES;
        };
        return Numbers.filter {
            Slot: Int ->
            val Stack: ItemStack = Menu.getSlot(Slot).item;
            Slot !in Skip && !Stack.hasFoil() && Path(Stack) != (if (Hinted) HINT_DONE_PANE else DONE_PANE) && Stack.count > Done;
        }.sortedBy {
            Slot: Int -> Menu.getSlot(Slot).item.count;
        };
    }

    private fun SameColor(Menu: AbstractContainerMenu): List<Click> {
        val Positions: List<Int> = (0 until ContainerSize(Menu)).map {
            Slot: Int -> ColorOf(Menu.getSlot(Slot).item)?.let(CYCLE::indexOf) ?: -1;
        };
        val Fixed: Int? = Positions.indices.firstOrNull {
            Slot: Int -> Positions[Slot] >= 0 && Menu.getSlot(Slot).item.hasFoil();
        }?.let {
            Slot: Int -> Positions[Slot];
        };
        val Target: Int = Fixed ?: CYCLE.indices.minByOrNull {
            Candidate: Int -> Positions.filter {
                Each: Int -> Each >= 0;
            }.sumOf {
                Each: Int -> minOf(Math.floorMod(Candidate - Each, CYCLE.size), Math.floorMod(Each - Candidate, CYCLE.size));
            };
        } ?: return listOf();
        return Positions.indices.filter {
            Slot: Int -> Positions[Slot] >= 0 && Positions[Slot] != Target;
        }.map {
            Slot: Int ->
            val Forward: Int = Math.floorMod(Target - Positions[Slot], CYCLE.size);
            val Backward: Int = CYCLE.size - Forward;
            if (Forward <= Backward) Click(Slot, LEFT_BUTTON, Forward) else Click(Slot, RIGHT_BUTTON, Backward);
        };
    }

    fun MelodyButton(Menu: AbstractContainerMenu): Int {
        val Size: Int = ContainerSize(Menu);
        val TargetColumn: Int = (0 until minOf(ROW, Size)).lastOrNull {
            Column: Int -> Path(Menu.getSlot(Column).item) in MELODY_TARGETS;
        } ?: return -1;
        val Button: Int = (MELODY_BUTTON_COLUMN until Size step ROW).lastOrNull {
            Slot: Int -> Path(Menu.getSlot(Slot).item) in MELODY_BUTTONS;
        } ?: return -1;
        val RowStart: Int = Button - MELODY_BUTTON_COLUMN;
        val CursorColumn: Int = (0 until MELODY_BUTTON_COLUMN).lastOrNull {
            Column: Int -> Path(Menu.getSlot(RowStart + Column).item) in MELODY_CURSORS;
        } ?: return -1;
        return if (CursorColumn == TargetColumn) Button else -1;
    }

    fun Targets(Menu: AbstractContainerMenu, Type: Kind, Title: String): List<Int> {
        val Slots: List<Int> = (0 until ContainerSize(Menu)).filter {
            Slot: Int -> !Menu.getSlot(Slot).item.isEmpty && Path(Menu.getSlot(Slot).item) != BORDER_PANE;
        };
        return when (Type) {
            Kind.LETTER -> {
                val Letter: Char? = FirstLetter(Normalize(Title).substringAfter(LETTER_PREFIX));
                Slots.filter {
                    Slot: Int -> Letter != null && FirstLetter(Fold(Menu.getSlot(Slot).item.hoverName.string)) == Letter;
                };
            }
            Kind.COLOR -> {
                val Color: String? = ColorOfTitle(Title);
                Slots.filter {
                    Slot: Int -> Color != null && ColorOf(Menu.getSlot(Slot).item) == Color;
                };
            }
            else -> listOf();
        };
    }

    private fun OpenSlots(Menu: AbstractContainerMenu, Matching: List<Int>): List<Int> {
        val Marked: Set<Int> = Matching.filter {
            Slot: Int -> Menu.getSlot(Slot).item.hasFoil() && !GlintsAlone(Menu.getSlot(Slot).item);
        }.toSet();
        if (GlintMenu.get() !== Menu || !Marked.containsAll(MarkedSlots)) GlintClicks.clear();
        GlintMenu = WeakReference(Menu);
        MarkedSlots = Marked;
        val Now: Long = System.currentTimeMillis();
        val Open: List<Int> = Matching - Marked - GlintClicks;
        if (Open.isNotEmpty()) LastOpenAt = Now;
        if (Now - LastOpenAt > LOST_CLICK_MILLIS) GlintClicks.clear();
        return Open;
    }

    private fun GlintsAlone(Stack: ItemStack): Boolean {
        return Stack.item.defaultInstance.hasFoil();
    }

    private fun FirstLetter(Text: String): Char? {
        return Text.firstOrNull {
            Each: Char -> Each.isLetter();
        }?.uppercaseChar();
    }

    private fun ColorOfTitle(Title: String): String? {
        val Tail: String = Normalize(Title).substringAfter(COLOR_PREFIX).replace("items", "").replace("!", "").trim().replace(' ', '_');
        val Alias: Map.Entry<String, String>? = COLOR_ALIASES.entries.firstOrNull {
            Each: Map.Entry<String, String> -> Tail.startsWith(Each.key);
        };
        if (Alias != null) return Alias.value;
        return COLORS.firstOrNull {
            Color: String -> Tail == Color || Tail.startsWith(Color + "_");
        };
    }

    private fun ColorOf(Stack: ItemStack): String? {
        val Item: String = Path(Stack);
        if (Item.isEmpty()) return null;
        return COLORS.firstOrNull {
            Color: String -> Item.startsWith(Color + "_");
        } ?: DYE_COLORS[Item];
    }

    private fun Normalize(Title: String): String {
        return Fold(Title).lowercase(Locale.ROOT).replace("colour", "color");
    }

    private fun Fold(Text: String): String {
        return Text.map {
            Each: Char ->
            val Index: Int = LOOKALIKES.indexOf(Each);
            if (Index >= 0) LATIN[Index] else Each;
        }.joinToString("");
    }

    fun ContainerSize(Menu: AbstractContainerMenu): Int {
        return maxOf(0, Menu.slots.size - PLAYER_SLOTS);
    }

    fun Path(Stack: ItemStack): String {
        if (Stack.isEmpty) return "";
        return BuiltInRegistries.ITEM.getKey(Stack.item).path;
    }

    fun Signature(Stack: ItemStack): String {
        return Path(Stack) + ":" + Stack.hasFoil();
    }

    class Predictor {
        private class Entry(var Signature: String, var Sent: Int, var At: Long);

        private val Entries: MutableMap<Int, Entry> = mutableMapOf();
        private var WindowId: Int = -1;

        fun Sent(Menu: AbstractContainerMenu, Timeout: Long): Map<Int, Int> {
            if (Menu.containerId != WindowId) {
                WindowId = Menu.containerId;
                Entries.clear();
            }
            val Now: Long = System.currentTimeMillis();
            val Each: MutableIterator<MutableMap.MutableEntry<Int, Entry>> = Entries.entries.iterator();
            while (Each.hasNext()) {
                val Next: MutableMap.MutableEntry<Int, Entry> = Each.next();
                if (Next.key >= Menu.slots.size || Now - Next.value.At > Timeout) {
                    Each.remove();
                    continue;
                }
                val Current: String = Signature(Menu.getSlot(Next.key).item);
                if (Current == Next.value.Signature || Menu.getSlot(Next.key).item.isEmpty) continue;
                Next.value.Signature = Current;
                Next.value.Sent -= 1;
                Next.value.At = Now;
                if (Next.value.Sent <= 0) Each.remove();
            }
            return Entries.mapValues {
                Pair: Map.Entry<Int, Entry> -> Pair.value.Sent;
            };
        }

        fun Clicked(Menu: AbstractContainerMenu, Slot: Int) {
            val Existing: Entry? = Entries[Slot];
            if (Existing != null) {
                Existing.Sent += 1;
                Existing.At = System.currentTimeMillis();
                return;
            }
            Entries[Slot] = Entry(Signature(Menu.getSlot(Slot).item), 1, System.currentTimeMillis());
        }
    }

    fun ContainerButton(Pressed: Int): Int {
        return when (Pressed) {
            InputConstants.MOUSE_BUTTON_LEFT -> LEFT_BUTTON;
            InputConstants.MOUSE_BUTTON_RIGHT -> RIGHT_BUTTON;
            InputConstants.MOUSE_BUTTON_MIDDLE -> MIDDLE_BUTTON;
            else -> Pressed - InputConstants.MOUSE_BUTTON_4 + MIDDLE_BUTTON + 1;
        };
    }
}