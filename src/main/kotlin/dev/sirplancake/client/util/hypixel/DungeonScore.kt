package dev.sirplancake.client.util.hypixel;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.HypixelUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import kotlin.math.floor;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import kotlin.math.roundToInt;

object DungeonScore {
    private const val MAX_TIME: Int = 100;
    private const val MAX_ROOMS: Double = 60.0;
    private const val MAX_SECRETS: Double = 40.0;
    private const val BASE_SKILL: Int = 20;
    private const val MAX_SKILL: Double = 80.0;
    private const val MAX_CRYPTS: Int = 5;
    private const val MIMIC_BONUS: Int = 2;
    private const val PRINCE_BONUS: Int = 1;
    private const val MAX_BATS: Int = 5;
    private const val PUZZLE_PENALTY: Int = 10;
    private const val DEATH_PENALTY: Int = 2;
    private const val EZPZ_BONUS: Int = 10;
    private const val EZPZ: String = "EZPZ";
    private const val HTTP_OK: Int = 200;
    private const val MAYOR_REFRESH: Long = 1_800_000L;
    private const val MAYOR_RETRY: Long = 60_000L;
    private const val MAYOR_TIMEOUT: Long = 10L;
    private const val SWITCH_MILLIS: Long = 10_000L;
    private const val SETTLE_MILLIS: Long = 3000L;
    private const val BOSS_TICKS: Int = 40;
    private const val REWIND_SECONDS: Int = 5;
    private val SERVER: Regex = Regex("^Sending to server (\\w+)\\.\\.\\.");
    private val ELECTION: URI = URI.create("https://api.hypixel.net/v2/resources/skyblock/election");
    private val CLIENT: HttpClient = HttpClient.newHttpClient();
    private val DEATH: Regex = Regex("^\\s*☠ .+ became a ghost");
    private val TEAM_DEATHS: Regex = Regex("Team Deaths: (\\d+)");
    private const val ALL_SECRETS: Double = 100.0;
    private const val ENTRANCE_SCALE: Double = 0.7;
    private const val ENTRANCE: String = "E";
    private const val WATCHER_DONE: String = "[BOSS] The Watcher: You have proven yourself. You may pass.";
    private const val BOSS: String = "[BOSS] ";
    private const val PRINCE_KILL: String = "A Prince falls. +1 Bonus Score";
    private const val BAT_KILL: String = "A Bat has been slain. +1 Bonus Score";
    private const val DEATH_EVENT: Byte = 3;
    private val BOSSES: Map<Char, String> = mapOf('1' to "Bonzo", '2' to "Scarf", '3' to "The Professor", '4' to "Thorn", '5' to "Livid", '6' to "Sadan", '7' to "Maxor");
    private val MIMIC_FLOORS: Set<String> = setOf("F6", "F7", "M6", "M7");
    private val MIMIC_CHAT: List<String> = listOf("mimic dead", "mimic killed", "mimic has died", "\$skytils-dungeon-score-mimic\$", "you charmed a mimic");
    private val BAT_CHAT: List<String> = listOf("bat dead", "bat killed");
    private val PRINCE_CHAT: List<String> = listOf("prince dead", "prince killed", "prince has died", "prince slain", "\$skytils-dungeon-score-prince\$");
    private val CLEARED: Regex = Regex("^Cleared: (\\d+)%");
    private val ELAPSED: Regex = Regex("^Time Elapsed: (.+)$");
    private val UNIT: Regex = Regex("(\\d+)([hms])");
    private val SECRETS: Regex = Regex("Secrets Found: ([\\d.]+)%");
    private val SECRET_COUNT: Regex = Regex("Secrets Found: (\\d+)\\s*$");
    private val CRYPTS: Regex = Regex("Crypts: (\\d+)");
    private val ROOMS: Regex = Regex("Completed Rooms: (\\d+)");
    private val PUZZLE: Regex = Regex(": \\[([✔✖✦])]");
    private val UNFINISHED: Set<String> = setOf("✖", "✦");
    private val CODES: Regex = Regex("§.");
    private val SECRET_NEEDS: Map<String, Double> = mapOf(
        "E" to 0.3, "F1" to 0.3, "F2" to 0.4, "F3" to 0.5, "F4" to 0.6, "F5" to 0.7, "F6" to 0.85, "F7" to 1.0,
        "M1" to 1.0, "M2" to 1.0, "M3" to 1.0, "M4" to 1.0, "M5" to 1.0, "M6" to 1.0, "M7" to 1.0
    );
    private val TIME_LIMITS: Map<String, Int> = mapOf(
        "E" to 1200, "F1" to 600, "F2" to 600, "F3" to 600, "F4" to 720, "F5" to 600, "F6" to 720, "F7" to 840,
        "M1" to 480, "M2" to 480, "M3" to 480, "M4" to 480, "M5" to 480, "M6" to 600, "M7" to 840
    );
    private val SPEED_STEPS: List<Pair<Double, Double>> = listOf(20.0 to 2.0, 20.0 to 4.0, 10.0 to 5.0, 10.0 to 6.0);
    private const val SPEED_TAIL: Double = 7.0;

    var MimicDead: Boolean = false
        private set;
    var PrinceDead: Boolean = false
        private set;
    var MimicSeen: Boolean = false
        private set;
    var PrinceSeen: Boolean = false
        private set;
    var Bats: Int = 0
        private set;
    var Deaths: Int = 0
        private set;
    var InBoss: Boolean = false
        private set;
    var WatcherDone: Boolean = false
        private set;
    var Run: Int = 0
        private set;
    private var RoomsAtWatcher: Int = 0;
    private var OffGrid: Int = 0;
    private var LastElapsed: Int = 0;
    private var Server: String = "";
    private var RunServer: String? = null;
    private var OldLevel: ClientLevel? = null;
    private var SwitchedAt: Long = 0L;
    private var RunAt: Long = 0L;
    private var Active: Boolean = false;
    @Volatile private var Ezpz: Boolean = false;
    @Volatile private var MayorCheckedAt: Long = -MAYOR_REFRESH;

    fun Register() {
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, ""));
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
    }

    fun OnEntityEvent(Entity: LivingEntity, Event: Byte) {
        if (Event != DEATH_EVENT || !Active || InBoss || MimicDead) return;
        if (Entity !is Zombie || !Entity.isBaby || Dungeon.GetFloor() !in MIMIC_FLOORS) return;
        MimicDead = true;
        MimicSeen = true;
    }

    fun Score(): Int {
        val Floor: String = Dungeon.GetFloor() ?: return 0;
        val Sidebar: List<String> = HypixelUtil.GetSidebar();
        val Tab: List<String> = HypixelUtil.GetTabList();
        val Elapsed: Int = Seconds(HypixelUtil.Find(Sidebar, ELAPSED) ?: return 0);
        val Cleared: Int = HypixelUtil.FindNumber(Sidebar, CLEARED)?.toInt() ?: 0;
        val Completed: Int = HypixelUtil.FindNumber(Tab, ROOMS)?.toInt() ?: 0;
        val Secrets: Double = HypixelUtil.Find(Tab, SECRETS)?.toDoubleOrNull() ?: 0.0;
        val Crypts: Int = Crypts();
        val Entrance: Boolean = Floor == ENTRANCE;
        val Total: Double = if (Cleared > 0) Math.round(Completed / (Cleared / 100.0)).toDouble() else 0.0;
        val Effective: Int = Completed + ExtraRooms(Completed, Entrance);
        val Share: Double = if (Total > 0.0) Effective / Total else 0.0;
        val Parts: List<Int> = listOf(
            Speed(Elapsed, TIME_LIMITS[Floor] ?: MAX_TIME),
            Explore(Share, Secrets, SECRET_NEEDS[Floor] ?: 1.0),
            Skill(Share),
            Bonus(Floor, Crypts, Secrets)
        );
        if (!Entrance) return Parts.sum();
        return Parts.sumOf {
            Part: Int -> (Part * ENTRANCE_SCALE).roundToInt();
        };
    }

    fun Secrets(): Double {
        return HypixelUtil.Find(HypixelUtil.GetTabList(), SECRETS)?.toDoubleOrNull() ?: 0.0;
    }

    fun SecretsFound(): Int {
        return HypixelUtil.FindNumber(HypixelUtil.GetTabList(), SECRET_COUNT)?.toInt() ?: 0;
    }

    fun SecretsTotal(): Int {
        val Percent: Double = Secrets();
        val Found: Int = SecretsFound();
        return if (Percent > 0.0 && Found > 0) Math.round(Found * 100.0 / Percent).toInt() else 0;
    }

    fun HasMimic(): Boolean {
        return Dungeon.GetFloor() in MIMIC_FLOORS;
    }

    fun Crypts(): Int {
        return HypixelUtil.FindNumber(HypixelUtil.GetTabList(), CRYPTS)?.toInt() ?: 0;
    }

    private fun ExtraRooms(Completed: Int, Entrance: Boolean): Int {
        if (InBoss) return 0;
        val BloodDone: Boolean = WatcherDone && Completed > RoomsAtWatcher;
        return (if (BloodDone) 0 else 1) + if (Entrance) 0 else 1;
    }

    private fun Speed(Elapsed: Int, Limit: Int): Int {
        if (Elapsed <= Limit) return MAX_TIME;
        var Over: Double = (Elapsed - Limit) * 100.0 / Limit;
        var Lost: Double = 0.0;
        for ((Cap: Double, Divisor: Double) in SPEED_STEPS) {
            if (Over <= 0.0) break;
            Lost += minOf(Over, Cap) / Divisor;
            Over -= Cap;
        }
        if (Over > 0.0) Lost += Over / SPEED_TAIL;
        return (MAX_TIME - floor(Lost).toInt()).coerceAtLeast(0);
    }

    private fun Explore(Share: Double, Secrets: Double, Needed: Double): Int {
        val Rooms: Int = (Share * MAX_ROOMS).coerceIn(0.0, MAX_ROOMS).toInt();
        val Found: Int = floor(Secrets / Needed / 100.0 * MAX_SECRETS).coerceIn(0.0, MAX_SECRETS).toInt();
        return Rooms + Found;
    }

    private fun Skill(Share: Double): Int {
        val Rooms: Int = floor(Share * MAX_SKILL).coerceIn(0.0, MAX_SKILL).toInt();
        val DeathLoss: Int = TotalDeaths() * DEATH_PENALTY;
        return BASE_SKILL + (Rooms - Puzzles() * PUZZLE_PENALTY - DeathLoss).coerceIn(0, MAX_SKILL.toInt());
    }

    private fun Bonus(Floor: String, Crypts: Int, Secrets: Double): Int {
        var Bonus: Int = Crypts.coerceAtMost(MAX_CRYPTS) + if (Ezpz) EZPZ_BONUS else 0;
        if ((MimicDead || Secrets >= ALL_SECRETS) && Floor in MIMIC_FLOORS) Bonus += MIMIC_BONUS;
        if (PrinceDead) Bonus += PRINCE_BONUS;
        Bonus += Bats;
        return Bonus;
    }

    private fun Puzzles(): Int {
        return HypixelUtil.GetRawTabList().count {
            Line: String -> PUZZLE.find(Line)?.groupValues?.get(1) in UNFINISHED;
        };
    }

    private fun Seconds(Text: String): Int {
        return UNIT.findAll(Text).sumOf {
            Match: MatchResult -> Match.groupValues[1].toInt() * when (Match.groupValues[2]) {
                "h" -> 3600;
                "m" -> 60;
                else -> 1;
            };
        };
    }

    private fun Hear(Text: String) {
        SERVER.find(Text)?.let {
            Match: MatchResult -> Switch(Match.groupValues[1]);
        };
        if (!Active) return;
        val Lower: String = Text.lowercase();
        when {
            Text == WATCHER_DONE -> {
                WatcherDone = true;
                RoomsAtWatcher = HypixelUtil.FindNumber(HypixelUtil.GetTabList(), ROOMS)?.toInt() ?: 0;
            }
            IsFloorBoss(Text) -> InBoss = true;
            Text == PRINCE_KILL -> {
                PrinceDead = true;
                PrinceSeen = true;
            }
            Text == BAT_KILL -> Bats = (Bats + 1).coerceAtMost(MAX_BATS);
            BAT_CHAT.any {
                Phrase: String -> Lower.contains(Phrase);
            } -> Bats = Bats.coerceAtLeast(1);
            DEATH.containsMatchIn(Text) -> Deaths++;
        }
        val Mimic: Boolean = MIMIC_CHAT.any {
            Phrase: String -> Lower.contains(Phrase);
        };
        val Prince: Boolean = PRINCE_CHAT.any {
            Phrase: String -> Lower.contains(Phrase);
        };
        if (Mimic && !InBoss) MimicDead = true;
        if (Prince) PrinceDead = true;
    }

    fun BossOf(Floor: String): String? {
        return BOSSES[Floor.last()];
    }

    private fun IsFloorBoss(Text: String): Boolean {
        if (!Text.startsWith(BOSS)) return false;
        val Boss: String = Dungeon.GetFloor()?.let(::BossOf) ?: return false;
        return Text.startsWith(BOSS + Boss + ":");
    }

    fun TotalDeaths(): Int {
        return HypixelUtil.FindNumber(HypixelUtil.GetTabList(), TEAM_DEATHS)?.toInt() ?: Deaths;
    }

    private fun RefreshMayor() {
        val Now: Long = System.currentTimeMillis();
        if (Now - MayorCheckedAt < MAYOR_REFRESH) return;
        MayorCheckedAt = Now;
        val Request: HttpRequest = HttpRequest.newBuilder(ELECTION).timeout(Duration.ofSeconds(MAYOR_TIMEOUT)).GET().build();
        CLIENT.sendAsync(Request, HttpResponse.BodyHandlers.ofString()).thenAccept {
            Response: HttpResponse<String> ->
            check(Response.statusCode() == HTTP_OK);
            Ezpz = HasEzpz(JsonParser.parseString(Response.body()).asJsonObject);
        }.exceptionally {
            _: Throwable ->
            MayorCheckedAt = Now - MAYOR_REFRESH + MAYOR_RETRY;
            null;
        };
    }

    private fun HasEzpz(Root: JsonObject): Boolean {
        val Mayor: JsonObject = Root.getAsJsonObject("mayor") ?: return false;
        val Perks: Boolean = Mayor.getAsJsonArray("perks")?.any {
            Perk: JsonElement -> Perk.asJsonObject.get("name")?.asString == EZPZ;
        } == true;
        return Perks || Mayor.getAsJsonObject("minister")?.getAsJsonObject("perk")?.get("name")?.asString == EZPZ;
    }

    private fun Switch(Name: String) {
        Server = Name;
        OldLevel = Minecraft.getInstance().level;
        SwitchedAt = System.currentTimeMillis();
        Active = false;
    }

    private fun Switching(Game: Minecraft): Boolean {
        if (OldLevel == null) return false;
        if (Game.level === OldLevel && System.currentTimeMillis() - SwitchedAt < SWITCH_MILLIS) return true;
        OldLevel = null;
        return false;
    }

    private fun Tick(Game: Minecraft) {
        if (HypixelUtil.IsSkyBlock()) RefreshMayor();
        Active = !Switching(Game) && Dungeon.IsDungeon();
        if (!Active) return;
        val Elapsed: Int = HypixelUtil.Find(HypixelUtil.GetSidebar(), ELAPSED)?.let(::Seconds) ?: 0;
        if (Server != RunServer || (Elapsed > 0 && Elapsed + REWIND_SECONDS < LastElapsed)) Reset();
        if (Elapsed > 0) LastElapsed = Elapsed;
        OffGrid = if (Elapsed > 0 && Dungeon.IsOffGrid()) OffGrid + 1 else 0;
        if (OffGrid >= BOSS_TICKS && Dungeon.GetFloor() != ENTRANCE) InBoss = true;
    }

    fun InRun(): Boolean {
        return Active && System.currentTimeMillis() - RunAt > SETTLE_MILLIS;
    }

    private fun Reset() {
        Run++;
        RunServer = Server;
        RunAt = System.currentTimeMillis();
        LastElapsed = 0;
        OffGrid = 0;
        MimicDead = false;
        PrinceDead = false;
        MimicSeen = false;
        PrinceSeen = false;
        Bats = 0;
        Deaths = 0;
        InBoss = false;
        WatcherDone = false;
        RoomsAtWatcher = 0;
    }
}
