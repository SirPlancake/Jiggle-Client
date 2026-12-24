package dev.sirplancake.client.module.misc.automation;

import dev.sirplancake.client.module.misc.automation.ExperimentSolver.Result;
import dev.sirplancake.client.util.ChatUtil;
import java.util.TreeMap;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

class SequenceSolver(private val Mode: Kind) : ExperimentSolver {
    enum class Kind {
        CHRONOMATRON,
        ULTRASEQUENCER
    }

    companion object {
        private const val MAX_ROUNDS: Int = 30;
        private const val ROUND_LABEL: String = "Round: ";
        private const val LIT: String = "_terracotta";
        private const val GLASS: String = "_stained_glass";
        private const val DYE: String = "_dye";
        private val NUMBER: Regex = Regex("\\d+");
    }

    override val Prefix: String = if (Mode == Kind.CHRONOMATRON) "Chronomatron (" else "Ultrasequencer (";
    override val Game: String = if (Mode == Kind.CHRONOMATRON) "Chronomatron" else "Ultrasequencer";

    private val Sequence: MutableList<Int> = mutableListOf();
    private val Heard: MutableList<Int> = mutableListOf();
    private val Colors: MutableMap<Int, String> = mutableMapOf();
    private var Next: Int = 0;
    private var WasTurn: Boolean = false;
    private var Round: Int = 0;
    private var LastColor: String = "";

    override fun Reset() {
        Sequence.clear();
        Heard.clear();
        Colors.clear();
        Next = 0;
        WasTurn = false;
        Round = 0;
        LastColor = "";
    }

    override fun Tick(CanClick: Boolean): Result {
        val Slots: List<Slot> = ExperimentMenu.Slots();
        if (Slots.isEmpty()) return Result.WAITING;
        val Turn: Boolean = Phase(Slots) ?: return Result.WAITING;
        if (!Turn) return Memorize(Slots);
        if (!WasTurn && !StartTurn(Slots)) return GiveUp();
        WasTurn = true;
        if (!CanClick || Next >= Sequence.size) return Result.WAITING;
        ExperimentMenu.Click(Sequence[Next++]);
        return Result.CLICKED;
    }

    private fun GiveUp(): Result {
        ChatUtil.Send("Missed a Chronomatron note, so the game ends here.");
        return Result.FINISHED;
    }

    private fun Memorize(Slots: List<Slot>): Result {
        if (WasTurn && !NewRound()) return Result.FINISHED;
        WasTurn = false;
        if (Mode == Kind.CHRONOMATRON) Listen(Slots) else Read(Slots);
        return Result.WAITING;
    }

    private fun NewRound(): Boolean {
        Round++;
        if (Round >= MAX_ROUNDS || (!AutoExperimentsModule.MaximizeXP.Value && Reached())) return false;
        if (Mode == Kind.ULTRASEQUENCER) Sequence.clear();
        Heard.clear();
        Next = 0;
        LastColor = "";
        return true;
    }

    private fun Reached(): Boolean {
        val Target: Int = AutoExperimentsModule.TargetSeries;
        return Round >= RoundCap() || (Target > 0 && Sequence.size >= Target);
    }

    private fun RoundCap(): Int {
        val Cap: Int = if (Mode == Kind.CHRONOMATRON) AutoExperimentsModule.ChronomatronRound.Value else AutoExperimentsModule.UltrasequencerRound.Value;
        return Cap - AutoExperimentsModule.Serums.Value;
    }

    private fun StartTurn(Slots: List<Slot>): Boolean {
        if (Mode != Kind.CHRONOMATRON) return true;
        Listen(Slots);
        if (Heard.isEmpty()) return false;
        val Shown: Int = RoundShown(Slots);
        val Want: Int = if (Shown > 0) Shown else maxOf(Heard.size, Sequence.size + 1);
        if (Sequence.isNotEmpty() && Sequence.size == Want - 1) return AddNote();
        if (Heard.size < Want) return false;
        Sequence.clear();
        Sequence.addAll(Heard.takeLast(Want));
        return true;
    }

    private fun AddNote(): Boolean {
        if (!HeardWhole() && NewNotes() != 1) return false;
        Sequence.add(Heard.last());
        return true;
    }

    private fun HeardWhole(): Boolean {
        val Whole: List<Int> = Heard.takeLast(Sequence.size + 1);
        return Whole.size == Sequence.size + 1 && Sequence.indices.all {
            Index: Int -> SamePad(Whole[Index], Sequence[Index]);
        };
    }

    private fun NewNotes(): Int {
        val Notes: List<Int> = if (SamePad(Heard.first(), Sequence.last())) Heard.drop(1) else Heard;
        var Matched: Int = 0;
        for (Known: Int in Sequence) if (Matched < Notes.size && SamePad(Notes[Matched], Known)) Matched++;
        return Notes.size - Matched;
    }

    private fun SamePad(First: Int, Second: Int): Boolean {
        return Colors[First] == Colors[Second];
    }

    private fun Phase(Slots: List<Slot>): Boolean? {
        Slots.forEach {
            Entry: Slot ->
            if (Entry.item.`is`(Items.CLOCK)) return true;
            if (Entry.item.`is`(Items.GLOWSTONE)) return false;
        };
        return null;
    }

    private fun RoundShown(Slots: List<Slot>): Int {
        val Label: String = Slots.map {
            Entry: Slot -> ExperimentMenu.Name(Entry.item);
        }.firstOrNull {
            Name: String -> Name.startsWith(ROUND_LABEL);
        } ?: return -1;
        return Label.removePrefix(ROUND_LABEL).trim().toIntOrNull() ?: -1;
    }

    private fun Listen(Slots: List<Slot>) {
        val Lit: Int = Slots.indexOfFirst {
            Entry: Slot -> IsLit(Entry.item);
        };
        val Color: String = if (Lit == -1) "" else ColorOf(Slots[Lit].item);
        if (Lit != -1 && Color != LastColor) {
            Heard.add(Lit);
            Colors[Lit] = Color;
        }
        LastColor = Color;
    }

    private fun ColorOf(Stack: ItemStack): String {
        return ExperimentMenu.ItemID(Stack).removeSuffix(LIT).removeSuffix(GLASS);
    }

    private fun IsLit(Stack: ItemStack): Boolean {
        if (Stack.isEmpty || IsStatus(Stack) || Stack.`is`(Items.BOOKSHELF)) return false;
        return ExperimentMenu.ItemID(Stack).endsWith(LIT) || Stack.hasFoil();
    }

    private fun Read(Slots: List<Slot>) {
        val Numbers: TreeMap<Int, Int> = TreeMap();
        Slots.forEachIndexed {
            Index: Int, Entry: Slot ->
            val Stack: ItemStack = Entry.item;
            val Name: String = ExperimentMenu.Name(Stack);
            if (Stack.isEmpty || IsStatus(Stack)) return@forEachIndexed;
            if (Name.matches(NUMBER)) Numbers[Name.toInt()] = Index;
            else if (ExperimentMenu.ItemID(Stack).endsWith(DYE)) Numbers[Stack.count] = Index;
        };
        if (Numbers.size <= Sequence.size) return;
        Sequence.clear();
        Sequence.addAll(Numbers.values);
    }

    private fun IsStatus(Stack: ItemStack): Boolean {
        return Stack.`is`(Items.GLOWSTONE) || Stack.`is`(Items.CLOCK);
    }
}
