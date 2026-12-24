package dev.sirplancake.client.module.misc.automation;

import kotlin.math.ceil;

enum class MuseumPriority(val Label: String) {
    VALUE("Best Value"),
    CHEAPEST("Cheapest"),
    BIGGEST("Fewest Crafts");

    companion object {
        fun Of(Label: String): MuseumPriority {
            return entries.firstOrNull {
                Entry: MuseumPriority -> Entry.Label == Label;
            } ?: VALUE;
        }
    }
}

class MuseumGoal(val ID: String, val Name: String, val Crafts: Map<String, Int>, val Cost: Double, val Used: Map<String, Int>);

class MuseumPlan(val Goals: List<MuseumGoal>, val Start: Int, val End: Int, val Target: Int, val Cost: Double, val Kept: List<String>);

class MuseumPlanner(private val Book: MuseumBook, private val Prices: Map<String, Double>, private val Owned: Set<String>, private val Stock: Map<String, Int>, private val Blocked: Set<String>, private val Priority: MuseumPriority, private val Ready: Set<String>) {
    companion object {
        private const val MAX_CRAFTS: Int = 24;
        private const val MINIMUM_COST: Double = 1.0;
    }

    private class Draft(val Stock: MutableMap<String, Int>) {
        val Crafts: MutableMap<String, Int> = linkedMapOf();
        val Used: MutableMap<String, Int> = linkedMapOf();
        val Visiting: MutableSet<String> = linkedSetOf();
        var Cost: Double = 0.0;
    }

    fun Plan(Donated: Set<String>, Target: Int, Limit: Double): MuseumPlan {
        val Covered: MutableSet<String> = Book.Covered(Donated).toMutableSet();
        val Start: Int = Book.Worth(Covered);
        val Left: MutableMap<String, Int> = Stock.toMutableMap();
        val Kept: List<String> = Book.Craftable().filter {
            ID: String -> ID !in Covered && Owns(ID);
        };
        val Open: MutableMap<String, MuseumGoal> = linkedMapOf();
        for (ID: String in Book.Craftable()) {
            if (ID in Covered || ID in Kept) continue;
            Open[ID] = Build(ID, Left) ?: continue;
        }
        val Goals: MutableList<MuseumGoal> = mutableListOf();
        var Spent: Double = 0.0;
        while (Book.Worth(Covered) < Target) {
            val Next: String = Open.values.filter {
                Goal: MuseumGoal -> Spent + Goal.Cost <= Limit && Gain(Goal, Covered) > 0;
            }.minWithOrNull(compareBy({
                Goal: MuseumGoal -> Rank(Goal, Gain(Goal, Covered));
            }, MuseumGoal::Cost))?.ID ?: break;
            Open.remove(Next);
            val Goal: MuseumGoal = Build(Next, Left) ?: continue;
            if (Spent + Goal.Cost > Limit) continue;
            Goal.Used.forEach {
                (Part: String, Count: Int) -> Left.merge(Part, -Count, Int::plus);
            };
            Goals.add(Goal);
            Spent += Goal.Cost;
            Covered.addAll(Book.Chain(Next));
        }
        val Final: List<MuseumGoal> = Trim(Goals, Donated, Target);
        val Needed: Set<String> = Final.flatMap {
            Goal: MuseumGoal -> Goal.Used.keys;
        }.toSet();
        val Unused: List<String> = Kept.filter {
            ID: String -> Book.Pieces(ID).none(Needed::contains);
        };
        return MuseumPlan(Final, Start, Total(Final, Donated), Target, Final.sumOf(MuseumGoal::Cost), Unused.map(Book::Name));
    }

    private fun Rank(Goal: MuseumGoal, Gained: Int): Double {
        return when (Priority) {
            MuseumPriority.VALUE -> Goal.Cost.coerceAtLeast(MINIMUM_COST) / Gained;
            MuseumPriority.CHEAPEST -> Goal.Cost;
            MuseumPriority.BIGGEST -> -Gained.toDouble();
        }
    }

    private fun Trim(Goals: List<MuseumGoal>, Donated: Set<String>, Target: Int): List<MuseumGoal> {
        val Kept: MutableList<MuseumGoal> = Goals.toMutableList();
        val Needed: Int = Total(Goals, Donated).coerceAtMost(Target);
        for (Goal: MuseumGoal in Goals.sortedByDescending(MuseumGoal::Cost)) {
            if (Total(Kept - Goal, Donated) >= Needed) Kept.remove(Goal);
        }
        return Kept;
    }

    private fun Total(Goals: List<MuseumGoal>, Donated: Set<String>): Int {
        return Book.Worth(Book.Covered(Donated + Goals.map(MuseumGoal::ID)));
    }

    private fun Gain(Goal: MuseumGoal, Covered: Set<String>): Int {
        return Book.Worth(Book.Chain(Goal.ID) - Covered);
    }

    private fun Owns(ID: String): Boolean {
        val Pieces: List<String> = Book.Pieces(ID);
        return Pieces.all(Ready::contains) || Pieces.any {
            Piece: String -> Piece in Owned && Piece !in Ready;
        };
    }

    private fun Build(ID: String, Left: Map<String, Int>): MuseumGoal? {
        val Work: Draft = Draft(Left.toMutableMap());
        for (Piece: String in Book.Pieces(ID)) {
            if (Piece in Ready) continue;
            if (!Craft(Piece, 1, Work)) return null;
        }
        if (Work.Crafts.values.sum() > MAX_CRAFTS) return null;
        return MuseumGoal(ID, Book.Name(ID), Work.Crafts, Work.Cost, Work.Used);
    }

    private fun Craft(ID: String, Count: Int, Work: Draft): Boolean {
        if (ID in Blocked) return false;
        val Recipe: MuseumRecipe = Book.Recipe(ID) ?: return false;
        if (!Work.Visiting.add(ID)) return false;
        val Times: Int = ceil(Count.toDouble() / Recipe.Makes).toInt();
        for ((Part: String, Each: Int) in Recipe.Parts) {
            if (!Gather(Part, Each * Times, Work)) return false;
        }
        Work.Visiting.remove(ID);
        Work.Crafts.merge(ID, Times, Int::plus);
        return true;
    }

    private fun Gather(ID: String, Count: Int, Work: Draft): Boolean {
        val Price: Double? = Prices[ID];
        if (Price == null && ID in Owned && !Book.IsMaterial(ID)) return false;
        val Taken: Int = (Work.Stock[ID] ?: 0).coerceIn(0, Count);
        if (Taken > 0) {
            Work.Stock.merge(ID, -Taken, Int::plus);
            Work.Used.merge(ID, Taken, Int::plus);
        }
        if (Taken == Count) return true;
        if (Price == null) return Craft(ID, Count - Taken, Work);
        Work.Cost += Price * (Count - Taken);
        return true;
    }
}