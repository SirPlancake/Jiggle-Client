package dev.sirplancake.client.profile;

class SkillTable(val ID: String, val Name: String, val Cap: Int, val Totals: List<Double>);

class SkillStat(val ID: String, val Name: String, val Experience: Double, val Progress: LevelProgress);

class ClassStat(val ID: String, val Name: String, val Experience: Double, val Progress: LevelProgress, val Selected: Boolean);

class FloorStat(val Name: String, val Runs: Int, val BestScore: Int, val Fastest: Double, val FastestS: Double, val FastestSPlus: Double);

class SlayerStat(val ID: String, val Name: String, val Experience: Double, val Progress: LevelProgress, val Kills: List<Int>);

class PetStat(val Name: String, val Tier: Rarity, val Experience: Double, val Progress: LevelProgress, val Active: Boolean, val HeldItem: String?);

class DungeonStats(val Experience: Double, val Progress: LevelProgress, val Secrets: Int, val Runs: Int, val Classes: List<ClassStat>, val Floors: List<FloorStat>, val MasterFloors: List<FloorStat>) {
    val SecretsPerRun: Double = if (Runs == 0) 0.0 else Secrets.toDouble() / Runs;
    val ClassAverage: Double = Classes.map {
        Entry: ClassStat -> minOf(Entry.Progress.Exact(), Leveling.CATACOMBS_CAP.toDouble());
    }.average();
}

class SkyBlockProfile(
    val Name: String,
    val Mode: String?,
    val Selected: Boolean,
    val Level: LevelProgress,
    val Purse: Double?,
    val Bank: Double?,
    val FairySouls: Int,
    val Deaths: Int,
    val Skills: List<SkillStat>,
    val SkillAverage: Double?,
    val Dungeons: DungeonStats,
    val Slayers: List<SlayerStat>,
    val Pets: List<PetStat>,
    val Source: WorthSource
) {
    val Hidden: Boolean = Skills.isEmpty() && Purse == null && Level.Level == 0 && Level.Current <= 0.0;
    var Worth: Networth? = null;
    var WorthProblem: String? = null;
    var RetryAt: Long = Long.MAX_VALUE;

    fun Title(): String {
        return if (Mode == null) Name else Name + " (" + Mode + ")";
    }
}

class PlayerProfiles(val PlayerName: String, val RankColor: String, val Profiles: List<SkyBlockProfile>);

class ProfileProblem(Reason: String) : Exception(Reason);
