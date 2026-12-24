package dev.sirplancake.client.profile;

import net.minecraft.world.item.ItemStack;

class Good(val Name: String, private val Traded: Double, private val TopLevel: Int, private val StarLimit: Int, Look: () -> ItemStack) {
    companion object {
        private const val STAR: String = "✪";
        private const val MASTER_STARS: String = "➊➋➌➍➎";
        private const val PLAIN_STARS: Int = 5;
        private const val WORST: Int = 4;

        fun Matching(Goods: List<Good>, Query: String, Count: Int): List<Good> {
            val Words: List<String> = Query.trim().lowercase().split(" ").filter(String::isNotEmpty);
            if (Words.isEmpty()) return listOf();
            return Goods.map {
                Found: Good -> Found to Found.Rank(Words);
            }.filter {
                Entry: Pair<Good, Int> -> Entry.second < WORST;
            }.sortedWith(compareBy({
                Entry: Pair<Good, Int> -> Entry.second;
            }, {
                Entry: Pair<Good, Int> -> -Entry.first.Traded;
            }, {
                Entry: Pair<Good, Int> -> Entry.first.Name.length;
            }, {
                Entry: Pair<Good, Int> -> Entry.first.Name;
            })).take(Count).map(Pair<Good, Int>::first);
        }
    }

    val Icon: ItemStack by lazy(Look);
    private val Plain: String = Name.lowercase();

    fun Title(MaxLevel: Boolean, Stars: Int): String {
        if (TopLevel > 0) return if (MaxLevel) "[Lvl " + TopLevel + "] " + Name else Name;
        val Shown: Int = minOf(Stars, StarLimit);
        if (Shown == 0) return Name;
        return Name + " " + STAR.repeat(minOf(Shown, PLAIN_STARS)) + (MASTER_STARS.getOrNull(Shown - PLAIN_STARS - 1) ?: "");
    }

    fun Query(MaxLevel: Boolean, Stars: Int): String {
        return if (TopLevel > 0 && !MaxLevel) "] " + Name else Title(MaxLevel, Stars);
    }

    private fun Rank(Words: List<String>): Int {
        val Query: String = Words.joinToString(" ");
        if (Plain.startsWith(Query)) return 0;
        if (Plain.contains(" " + Query)) return 1;
        if (Plain.contains(Query)) return 2;
        return if (Words.all(Plain::contains)) 3 else WORST;
    }
}