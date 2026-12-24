package dev.sirplancake.client.module.misc.automation;

import dev.sirplancake.client.module.misc.automation.ExperimentSolver.Result;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class SuperpairsSolver : ExperimentSolver {
    companion object {
        private const val SETTLE_TICKS: Int = 8;
        private const val REVEAL_LIMIT: Int = 60;
        private const val FLIP_LIMIT: Int = 40;
        private const val START_TICKS: Int = 60;
        private const val LAST_TURN: Int = 2;
        private const val BOOK_SCORE: Long = 4_000_000_000L;
        private const val POWER_SCORE: Long = 3_000_000_000L;
        private const val THOUSAND: Double = 1_000.0;
        private const val MILLION: Double = 1_000_000.0;
        private const val GLASS: String = "stained_glass";
        private const val BOOK: String = "enchanted_book";
        private const val BOTTLE: String = "experience_bottle";
        private const val EXP: String = "enchanting exp";
        private const val POWER_UP: String = "powerup";
        private const val SECOND_PROMPT: String = "second";
        private const val INSTANT_PROMPT: String = "instantly";
        private val CLICKS_LEFT: Regex = Regex("(?i)clicks?\\s*(?:left|remaining)\\D*(\\d+)|(?:remaining|left)\\s*clicks?\\D*(\\d+)");
        private val XP_AMOUNT: Regex = Regex("([\\d.]+)\\s*([kKmM]?)\\s*Enchanting Exp");
    }

    override val Prefix: String = "Superpairs (";
    override val Game: String = "Superpairs";

    private val Seen: MutableMap<Int, String> = mutableMapOf();
    private val PowerUps: MutableSet<Int> = mutableSetOf();
    private var Prompt: String = "";
    private var Ticks: Int = 0;
    private var RevealWait: Int = 0;
    private var FlipWait: Int = 0;
    private var PairA: Int = -1;
    private var PairB: Int = -1;
    private var First: Int = -1;
    private var Planned: Int = -1;
    private var Settle: Int = 0;

    override fun Reset() {
        Seen.clear();
        PowerUps.clear();
        Prompt = "";
        Ticks = 0;
        RevealWait = 0;
        FlipWait = 0;
        First = -1;
        Planned = -1;
        Settle = 0;
        ClearPair();
    }

    override fun Tick(CanClick: Boolean): Result {
        val Slots: List<Slot> = ExperimentMenu.Slots();
        if (Slots.isEmpty()) return Result.WAITING;
        val Hidden: List<Int> = Remember(Slots);
        Ticks++;
        val Left: Int? = ClicksLeft(Slots);
        if (Left != null && Left <= 0 && First == -1) return Result.FINISHED;
        if (Settle > 0) {
            Settle--;
            return Result.WAITING;
        }
        if (Hidden.isEmpty()) return if (Ticks < START_TICKS) Result.WAITING else Result.FINISHED;
        if (!CanClick) return Result.WAITING;
        return if (First == -1) Begin(Hidden, Left) else Finish(Hidden);
    }

    private fun Remember(Slots: List<Slot>): List<Int> {
        val Hidden: MutableList<Int> = mutableListOf();
        Slots.forEachIndexed {
            Index: Int, Entry: Slot ->
            val Stack: ItemStack = Entry.item;
            if (IsHidden(Stack)) Hidden.add(Index);
            else if (IsReward(Stack) && Index !in Seen) Note(Index, Stack);
        };
        Prompt = Hidden.firstOrNull()?.let {
            Index: Int -> ExperimentMenu.Name(Slots[Index].item);
        } ?: "";
        return Hidden;
    }

    private fun Note(Index: Int, Stack: ItemStack) {
        Seen[Index] = KeyOf(Stack);
        val PowerUp: Boolean = ExperimentMenu.Lore(Stack).any {
            Line: String -> Line.contains(POWER_UP, true);
        };
        if (PowerUp) PowerUps.add(Index);
    }

    private fun Begin(Hidden: List<Int>, Left: Int?): Result {
        if (FlipWait > 0) {
            if ((PairA in Hidden && PairB in Hidden) || --FlipWait == 0) {
                ClearPair();
                FlipWait = 0;
            }
            return Result.WAITING;
        }
        if (PairB in PowerUps) {
            if (Prompt.contains(SECOND_PROMPT)) First = PairA;
            ClearPair();
            return Result.WAITING;
        }
        if (MismatchShowing(Hidden)) {
            ExperimentMenu.Click(Hidden[0]);
            FlipWait = FLIP_LIMIT;
            return Result.CLICKED;
        }
        ClearPair();
        val Known: Pair<Int, Int>? = Choose(BestPair(Hidden), Hidden, Left);
        First = Known?.first ?: RandomUnknown(Hidden, -1);
        Planned = Known?.second ?: -1;
        if (First == -1) return Result.FINISHED;
        ExperimentMenu.Click(First);
        if (Prompt.contains(INSTANT_PROMPT)) {
            Release();
            Settle = SETTLE_TICKS;
        }
        return Result.CLICKED;
    }

    private fun Choose(Known: Pair<Int, Int>?, Hidden: List<Int>, Left: Int?): Pair<Int, Int>? {
        if (Known == null || !AutoExperimentsModule.AvoidXP.Value || !IsXP(Seen[Known.first] ?: "")) return Known;
        val LastTurn: Boolean = Left != null && Left <= LAST_TURN;
        return if (LastTurn || RandomUnknown(Hidden, -1) == -1) Known else null;
    }

    private fun Finish(Hidden: List<Int>): Result {
        val Key: String? = Seen[First];
        if (Key == null || First in Hidden) {
            if (++RevealWait > REVEAL_LIMIT) Release();
            return Result.WAITING;
        }
        if (First in PowerUps) {
            Release();
            return Result.WAITING;
        }
        RevealWait = 0;
        val Second: Int = SecondPick(Key, Hidden);
        if (Second == -1) return Result.FINISHED;
        ExperimentMenu.Click(Second);
        PairA = First;
        PairB = Second;
        First = -1;
        Planned = -1;
        Settle = SETTLE_TICKS;
        return Result.CLICKED;
    }

    private fun Release() {
        First = -1;
        Planned = -1;
        RevealWait = 0;
    }

    private fun SecondPick(Key: String, Hidden: List<Int>): Int {
        if (Planned != -1) return Planned;
        val Twin: Int = Twin(First, Key, Hidden);
        if (Twin != -1) return Twin;
        val Unknown: Int = RandomUnknown(Hidden, First);
        if (Unknown != -1) return Unknown;
        return Hidden.firstOrNull {
            Index: Int -> Index != First && Index !in PowerUps;
        } ?: -1;
    }

    private fun BestPair(Hidden: List<Int>): Pair<Int, Int>? {
        val Groups: Map<String, List<Int>> = Seen.filterKeys {
            Index: Int -> Index in Hidden && Index !in PowerUps;
        }.entries.groupBy({
            Entry: Map.Entry<Int, String> -> Entry.value;
        }, {
            Entry: Map.Entry<Int, String> -> Entry.key;
        });
        val Best: Map.Entry<String, List<Int>> = Groups.entries.filter {
            Entry: Map.Entry<String, List<Int>> -> Entry.value.size >= 2;
        }.maxByOrNull {
            Entry: Map.Entry<String, List<Int>> -> Score(Entry.key);
        } ?: return null;
        return Pair(Best.value[0], Best.value[1]);
    }

    private fun Score(Key: String): Long {
        if (Key.startsWith(BOOK)) return BOOK_SCORE;
        if (!IsXP(Key)) return POWER_SCORE;
        return XPAmount(Key);
    }

    private fun XPAmount(Key: String): Long {
        val Match: MatchResult = XP_AMOUNT.find(Key) ?: return 0L;
        val Amount: Double = Match.groupValues[1].toDoubleOrNull() ?: return 0L;
        return when (Match.groupValues[2].lowercase()) {
            "k" -> (Amount * THOUSAND).toLong();
            "m" -> (Amount * MILLION).toLong();
            else -> Amount.toLong();
        };
    }

    private fun MismatchShowing(Hidden: List<Int>): Boolean {
        if (PairA == -1 || PairB == -1 || PairA in Hidden || PairB in Hidden) return false;
        val KeyA: String = Seen[PairA] ?: return false;
        val KeyB: String = Seen[PairB] ?: return false;
        return KeyA != KeyB;
    }

    private fun Twin(Self: Int, Key: String, Hidden: List<Int>): Int {
        return Seen.entries.firstOrNull {
            Entry: Map.Entry<Int, String> -> Entry.key != Self && Entry.value == Key && Entry.key in Hidden;
        }?.key ?: -1;
    }

    private fun RandomUnknown(Hidden: List<Int>, Exclude: Int): Int {
        return Hidden.filter {
            Index: Int -> Index != Exclude && Index !in Seen;
        }.randomOrNull() ?: -1;
    }

    private fun ClearPair() {
        PairA = -1;
        PairB = -1;
    }

    private fun IsHidden(Stack: ItemStack): Boolean {
        return !Stack.isEmpty && ExperimentMenu.ItemID(Stack).contains(GLASS) && ExperimentMenu.Name(Stack).isNotBlank();
    }

    private fun IsReward(Stack: ItemStack): Boolean {
        val Name: String = ExperimentMenu.Name(Stack);
        if (Stack.isEmpty || Name.isBlank() || Name.startsWith("Remaining Clicks") || Name.startsWith("Timer")) return false;
        if (ExperimentMenu.ItemID(Stack).contains(GLASS)) return false;
        return listOf(Items.ARROW, Items.BARRIER, Items.CLOCK, Items.GLOWSTONE, Items.BOOKSHELF).none {
            Kind: Item -> Stack.`is`(Kind);
        };
    }

    private fun KeyOf(Stack: ItemStack): String {
        val Key: String = ExperimentMenu.ItemID(Stack) + "|" + ExperimentMenu.Name(Stack);
        if (!Stack.`is`(Items.ENCHANTED_BOOK)) return Key;
        val Lore: List<String> = ExperimentMenu.Lore(Stack);
        return if (Lore.isEmpty()) Key else Key + "|" + Lore[0];
    }

    private fun IsXP(Key: String): Boolean {
        return Key.startsWith(BOTTLE) || Key.lowercase().contains(EXP);
    }

    private fun ClicksLeft(Slots: List<Slot>): Int? {
        Slots.forEach {
            Entry: Slot ->
            val Stack: ItemStack = Entry.item;
            if (Stack.isEmpty) return@forEach;
            (ExperimentMenu.Lore(Stack) + ExperimentMenu.Name(Stack)).forEach {
                Line: String ->
                val Match: MatchResult? = CLICKS_LEFT.find(Line);
                if (Match != null) return (Match.groups[1] ?: Match.groups[2])?.value?.toIntOrNull();
            };
        };
        return null;
    }
}
