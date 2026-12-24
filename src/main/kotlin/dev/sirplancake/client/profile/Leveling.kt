package dev.sirplancake.client.profile;

object Leveling {
    const val CATACOMBS_CAP: Int = 50;
    private const val CATACOMBS_STEP: Double = 200_000_000.0;
    private const val SKYBLOCK_STEP: Double = 100.0;
    private const val PET_CAP: Int = 100;
    private const val DRAGON_CAP: Int = 200;
    private const val DRAGON_FIRST: Double = 5555.0;
    private const val DRAGON_STEP: Double = 1_886_700.0;
    private const val BINGO: String = "BINGO";
    private const val PHOENIX: String = "PHOENIX";
    private const val TIER_BOOST: String = "PET_ITEM_TIER_BOOST";
    private val DRAGONS: Set<String> = setOf("GOLDEN_DRAGON", "JADE_DRAGON", "ROSE_DRAGON");
    private val CATACOMBS: List<Double> = Totals(listOf(
        50, 75, 110, 160, 230, 330, 470, 670, 950, 1340, 1890, 2665, 3760, 5260, 7380, 10300, 14400, 20000, 27600, 38000, 52500, 71500, 97000, 132000, 180000,
        243000, 328000, 445000, 600000, 800000, 1065000, 1410000, 1900000, 2500000, 3300000, 4300000, 5600000, 7200000, 9200000, 12000000, 15000000, 19000000,
        24000000, 30000000, 38000000, 48000000, 60000000, 75000000, 93000000, 116250000
    ).map(Int::toDouble));
    private val PET_STEPS: List<Double> = listOf(
        100, 110, 120, 130, 145, 160, 175, 190, 210, 230, 250, 275, 300, 330, 360, 400, 440, 490, 540, 600, 660, 730, 800, 880, 960, 1050, 1150, 1260, 1380, 1510,
        1650, 1800, 1960, 2130, 2310, 2500, 2700, 2920, 3160, 3420, 3700, 4000, 4350, 4750, 5200, 5700, 6300, 7000, 7800, 8700, 9700, 10800, 12000, 13300, 14700,
        16200, 17800, 19500, 21300, 23200, 25200, 27400, 29800, 32400, 35200, 38200, 41400, 44800, 48400, 52200, 56200, 60400, 64800, 69400, 74200, 79200, 84700,
        90700, 97200, 104200, 111700, 119700, 128200, 137200, 146700, 156700, 167700, 179700, 192700, 206700, 221700, 237700, 254700, 272700, 291700, 311700, 333700,
        357700, 383700, 411700, 441700, 476700, 516700, 561700, 611700, 666700, 726700, 791700, 861700, 936700, 1016700, 1101700, 1191700, 1286700, 1386700, 1496700,
        1616700, 1746700, 1886700
    ).map(Int::toDouble);

    fun FromTotals(Experience: Double, Totals: List<Double>, Cap: Int): LevelProgress {
        val Reached: Int = Totals.count {
            Total: Double -> Experience >= Total;
        }.coerceAtMost(Cap);
        val Start: Double = if (Reached == 0) 0.0 else Totals[Reached - 1];
        val Needed: Double = if (Reached >= minOf(Cap, Totals.size)) 0.0 else Totals[Reached] - Start;
        return LevelProgress(Reached, Experience - Start, Needed, Reached >= Totals.size);
    }

    fun Catacombs(Experience: Double): LevelProgress {
        val Beyond: Double = Experience - CATACOMBS.last();
        if (Beyond < 0.0) return FromTotals(Experience, CATACOMBS, CATACOMBS_CAP);
        return LevelProgress(CATACOMBS_CAP + (Beyond / CATACOMBS_STEP).toInt(), Beyond % CATACOMBS_STEP, CATACOMBS_STEP, true);
    }

    fun SkyBlock(Experience: Double): LevelProgress {
        return LevelProgress((Experience / SKYBLOCK_STEP).toInt(), Experience % SKYBLOCK_STEP, SKYBLOCK_STEP);
    }

    fun Pet(Type: String, Tier: Rarity, Experience: Double, Held: String?): LevelProgress {
        val Goals: List<Double> = PetTotals(Type, if (Held == TIER_BOOST && Type != PHOENIX) Boosted(Tier) else Tier);
        return FromTotals(Experience, Goals, Goals.size);
    }

    private fun Boosted(Tier: Rarity): Rarity {
        return Rarity.entries.getOrElse(Tier.ordinal + 1) {
            Tier;
        };
    }

    fun PetTotals(Type: String, Tier: Rarity): List<Double> {
        val Offset: Int = if (Type == BINGO) 0 else Tier.PetOffset;
        val Base: List<Double> = PET_STEPS.subList(Offset, Offset + PET_CAP - 1);
        return listOf(0.0) + Totals(if (Type in DRAGONS) Base + DragonSteps() else Base);
    }

    private fun DragonSteps(): List<Double> {
        return listOf(0.0, DRAGON_FIRST) + List(DRAGON_CAP - PET_CAP - 2) {
            _: Int -> DRAGON_STEP;
        };
    }

    private fun Totals(Steps: List<Double>): List<Double> {
        return Steps.runningReduce {
            Total: Double, Step: Double -> Total + Step;
        };
    }
}
