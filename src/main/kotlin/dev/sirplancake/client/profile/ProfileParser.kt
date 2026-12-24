package dev.sirplancake.client.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sirplancake.client.util.JsonUtil.Find;
import dev.sirplancake.client.util.JsonUtil.Number;
import dev.sirplancake.client.util.JsonUtil.Pretty;
import dev.sirplancake.client.util.JsonUtil.Text;
import dev.sirplancake.client.util.JsonUtil.Whole;

object ProfileParser {
    private const val FARMING: String = "FARMING";
    private const val TAMING: String = "TAMING";
    private const val FORAGING: String = "FORAGING";
    private const val BASE_CAP: Int = 50;
    private const val SLAYER_TIERS: Int = 5;
    private const val LAST_FLOOR: Int = 7;
    private val COSMETIC: Set<String> = setOf("RUNECRAFTING", "SOCIAL");
    private val FORAGING_LOGS: Map<String, Double> = mapOf("FIG_LOG" to 150_000.0, "MANGROVE_LOG" to 150_000.0, "HELIX_LOG" to 250_000.0);
    private val MODES: Map<String, String> = mapOf("ironman" to "Ironman", "island" to "Stranded", "bingo" to "Bingo");
    private val CLASSES: List<String> = listOf("healer", "mage", "berserk", "archer", "tank");
    private val SLAYER_TOTALS: List<Double> = listOf(10.0, 30.0, 250.0, 1500.0, 5000.0, 20000.0, 100000.0, 400000.0, 1000000.0);
    private val SLAYERS: List<Triple<String, String, List<Double>>> = listOf(
        Triple("zombie", "Revenant Horror", listOf(5.0, 15.0, 200.0, 1000.0, 5000.0, 20000.0, 100000.0, 400000.0, 1000000.0)),
        Triple("spider", "Tarantula Broodfather", listOf(5.0, 25.0, 200.0, 1000.0, 5000.0, 20000.0, 100000.0, 400000.0, 1000000.0)),
        Triple("wolf", "Sven Packmaster", SLAYER_TOTALS),
        Triple("enderman", "Voidgloom Seraph", SLAYER_TOTALS),
        Triple("blaze", "Inferno Demonlord", SLAYER_TOTALS),
        Triple("vampire", "Riftstalker Bloodfiend", listOf(20.0, 75.0, 240.0, 840.0, 2400.0))
    );

    fun Tables(Root: JsonObject): List<SkillTable> {
        return Root.getAsJsonObject("skills").entrySet().map {
            Entry: Map.Entry<String, JsonElement> ->
            val Data: JsonObject = Entry.value.asJsonObject;
            SkillTable(Entry.key, Data.get("name").asString, Data.get("maxLevel").asInt, Data.getAsJsonArray("levels").map {
                Level: JsonElement -> Level.asJsonObject.get("totalExpRequired").asDouble;
            });
        };
    }

    fun Profiles(Root: JsonObject, PlayerID: String, Tables: List<SkillTable>): List<SkyBlockProfile> {
        val Listed: JsonElement = Find(Root, "profiles") ?: return listOf();
        return Listed.asJsonArray.mapNotNull {
            Entry: JsonElement -> (Find(Entry.asJsonObject, "members", PlayerID) as? JsonObject)?.let {
                Member: JsonObject -> Profile(Entry.asJsonObject, Member, PlayerID, Tables);
            };
        }.sortedByDescending(SkyBlockProfile::Selected);
    }

    private fun Profile(Root: JsonObject, Member: JsonObject, PlayerID: String, Tables: List<SkillTable>): SkyBlockProfile {
        val Skills: List<SkillStat> = Skills(Root, Member, Tables);
        val Bank: Double? = Bank(Root, Member);
        return SkyBlockProfile(
            Text(Root, "cute_name") ?: "Unknown",
            Text(Root, "game_mode")?.let {
                Mode: String -> MODES[Mode] ?: Pretty(Mode);
            },
            Find(Root, "selected")?.asBoolean == true,
            Leveling.SkyBlock(Number(Member, "leveling", "experience") ?: 0.0),
            Number(Member, "currencies", "coin_purse"),
            Bank,
            Whole(Member, "fairy_soul", "total_collected"),
            Whole(Member, "player_data", "death_count"),
            Skills,
            SkillAverage(Skills),
            Dungeons(Member),
            Slayers(Member),
            Pets(Member),
            WorthSource(Member, Text(Root, "profile_id"), PlayerID, Bank)
        );
    }

    private fun Bank(Root: JsonObject, Member: JsonObject): Double? {
        val Balances: List<Double> = listOfNotNull(Number(Root, "banking", "balance"), Number(Member, "profile", "bank_account"));
        return if (Balances.isEmpty()) null else Balances.sum();
    }

    private fun Skills(Root: JsonObject, Member: JsonObject, Tables: List<SkillTable>): List<SkillStat> {
        if (Find(Member, "player_data", "experience") == null) return listOf();
        return Tables.map {
            Table: SkillTable ->
            val Experience: Double = Number(Member, "player_data", "experience", "SKILL_" + Table.ID) ?: 0.0;
            SkillStat(Table.ID, Table.Name, Experience, Leveling.FromTotals(Experience, Table.Totals, Cap(Root, Member, Table)));
        };
    }

    private fun SkillAverage(Skills: List<SkillStat>): Double? {
        val Levels: List<Double> = Skills.filter {
            Skill: SkillStat -> Skill.ID !in COSMETIC;
        }.map {
            Skill: SkillStat -> Skill.Progress.Exact();
        };
        return if (Levels.isEmpty()) null else Levels.average();
    }

    private fun Cap(Root: JsonObject, Member: JsonObject, Table: SkillTable): Int {
        val Raised: Int = when (Table.ID) {
            FARMING -> Whole(Member, "jacobs_contest", "perks", "farming_level_cap");
            TAMING -> Find(Member, "pets_data", "pet_care", "pet_types_sacrificed")?.asJsonArray?.size() ?: 0;
            FORAGING -> Whole(Member, "player_data", "experience", "SKILL_FORAGING_extra_level_cap") + LogUnlocks(Root, Member);
            else -> return Table.Cap;
        };
        return minOf(Table.Cap, BASE_CAP + Raised);
    }

    private fun LogUnlocks(Root: JsonObject, Member: JsonObject): Int {
        if (Find(Member, "collection") == null) return FORAGING_LOGS.size;
        val Members: List<JsonObject> = Root.getAsJsonObject("members").entrySet().mapNotNull {
            Entry: Map.Entry<String, JsonElement> -> Entry.value as? JsonObject;
        };
        return FORAGING_LOGS.count {
            (Log: String, Needed: Double) -> Members.sumOf {
                Player: JsonObject -> Number(Player, "collection", Log) ?: 0.0;
            } >= Needed;
        };
    }

    private fun Dungeons(Member: JsonObject): DungeonStats {
        val Experience: Double = Number(Member, "dungeons", "dungeon_types", "catacombs", "experience") ?: 0.0;
        val Floors: List<FloorStat> = (0..LAST_FLOOR).map {
            Level: Int -> Floor(Member, "catacombs", Level, if (Level == 0) "Entrance" else "F" + Level);
        };
        val MasterFloors: List<FloorStat> = (1..LAST_FLOOR).map {
            Level: Int -> Floor(Member, "master_catacombs", Level, "M" + Level);
        };
        val Runs: Int = (Floors + MasterFloors).sumOf(FloorStat::Runs);
        return DungeonStats(Experience, Leveling.Catacombs(Experience), Whole(Member, "dungeons", "secrets"), Runs, Classes(Member), Floors, MasterFloors);
    }

    private fun Classes(Member: JsonObject): List<ClassStat> {
        val Chosen: String? = Text(Member, "dungeons", "selected_dungeon_class");
        return CLASSES.map {
            ID: String ->
            val Experience: Double = Number(Member, "dungeons", "player_classes", ID, "experience") ?: 0.0;
            ClassStat(ID, Pretty(ID), Experience, Leveling.Catacombs(Experience), ID == Chosen);
        };
    }

    private fun Floor(Member: JsonObject, Type: String, Level: Int, Name: String): FloorStat {
        val Read: (String) -> Double = {
            Key: String -> Number(Member, "dungeons", "dungeon_types", Type, Key, Level.toString()) ?: 0.0;
        };
        return FloorStat(Name, Read("tier_completions").toInt(), Read("best_score").toInt(), Read("fastest_time"), Read("fastest_time_s"), Read("fastest_time_s_plus"));
    }

    private fun Slayers(Member: JsonObject): List<SlayerStat> {
        return SLAYERS.map {
            (ID: String, Name: String, Totals: List<Double>) ->
            val Experience: Double = Number(Member, "slayer", "slayer_bosses", ID, "xp") ?: 0.0;
            val Kills: List<Int> = (0 until SLAYER_TIERS).map {
                Tier: Int -> Whole(Member, "slayer", "slayer_bosses", ID, "boss_kills_tier_" + Tier);
            };
            SlayerStat(ID, Name, Experience, Leveling.FromTotals(Experience, Totals, Totals.size), Kills);
        };
    }

    private fun Pets(Member: JsonObject): List<PetStat> {
        val Listed: JsonElement = Find(Member, "pets_data", "pets") ?: return listOf();
        return Listed.asJsonArray.map {
            Entry: JsonElement -> Pet(Entry.asJsonObject);
        }.sortedWith(compareByDescending(PetStat::Active).thenByDescending(PetStat::Tier).thenByDescending(PetStat::Experience));
    }

    private fun Pet(Data: JsonObject): PetStat {
        val Type: String = Text(Data, "type") ?: "UNKNOWN";
        val Tier: Rarity = Rarity.Of(Text(Data, "tier"));
        val Experience: Double = Number(Data, "exp") ?: 0.0;
        val Held: String? = Text(Data, "heldItem");
        return PetStat(Pretty(Type), Tier, Experience, Leveling.Pet(Type, Tier, Experience, Held), Find(Data, "active")?.asBoolean == true, Held?.removePrefix("PET_ITEM_")?.let(::Pretty));
    }
}
