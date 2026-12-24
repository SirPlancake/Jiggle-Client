package dev.sirplancake.client.profile;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import dev.sirplancake.client.util.DownloadUtil;
import dev.sirplancake.client.util.JsonUtil;
import net.minecraft.client.Minecraft;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

object HypixelAPI {
    private const val PLAYER_URL: String = "https://api.minecraftservices.com/minecraft/profile/lookup/name/";
    private const val PROFILES_URL: String = "https://api.hypixel.net/v2/skyblock/profiles?uuid=";
    private const val RANK_URL: String = "https://api.hypixel.net/v2/player?uuid=";
    private const val MUSEUM_URL: String = "https://api.hypixel.net/v2/skyblock/museum?profile=";
    private const val BAZAAR_URL: String = "https://api.hypixel.net/v2/skyblock/bazaar";
    private const val ITEMS_URL: String = "https://api.hypixel.net/v2/resources/skyblock/items";
    private const val PRICES_URL: String = "https://raw.githubusercontent.com/SkyHelperBot/Prices/main/pricesV2.json";
    private const val SKILLS_URL: String = "https://api.hypixel.net/v2/resources/skyblock/skills";
    private const val KEY_HEADER: String = "API-Key";
    private const val RESET_HEADER: String = "RateLimit-Reset";
    private const val DEFAULT_RESET: String = "60";
    private const val OK: Int = 200;
    private const val FORBIDDEN: Int = 403;
    private const val NOT_FOUND: Int = 404;
    private const val TOO_MANY: Int = 429;
    private const val CACHE_MINUTES: Long = 5L;
    private const val CACHE_PLAYERS: Long = 5L;
    private const val PRICE_MILLIS: Long = 900_000L;
    private const val RETRY_MILLIS: Long = 5000L;
    private val TIMEOUT: Duration = Duration.ofSeconds(15);
    private val NAME: Regex = Regex("\\w{1,16}");
    private val KEY: Regex = Regex("[A-Za-z0-9-]+");
    private val HTTP: HttpClient by lazy {
        HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    };
    private val CACHE: Cache<String, PlayerProfiles> = CacheBuilder.newBuilder().concurrencyLevel(1).maximumSize(CACHE_PLAYERS).expireAfterWrite(Duration.ofMinutes(CACHE_MINUTES)).build();

    @Volatile
    private var Tables: List<SkillTable>? = null;
    @Volatile
    private var Items: JsonObject? = null;
    @Volatile
    private var Calculator: NetworthCalculator? = null;
    @Volatile
    private var PricedAt: Long = 0L;
    @Volatile
    private var PriceProblem: Throwable? = null;
    @Volatile
    private var PriceFailedAt: Long = 0L;

    fun Load(Name: String, OnLoaded: (PlayerProfiles) -> Unit, OnFailed: (String) -> Unit) {
        Run({
            Find(Name);
        }, OnLoaded, OnFailed);
    }

    fun LoadWorth(Profile: SkyBlockProfile) {
        if (Profile.Worth != null && System.currentTimeMillis() < Profile.RetryAt) return;
        Profile.WorthProblem = null;
        Profile.RetryAt = Long.MAX_VALUE;
        Run({
            ItemLook.Prepare();
            val Calculator: NetworthCalculator = Prices();
            val Donated: Result<JsonObject?> = Museum(Profile.Source);
            Calculator.Calculate(Profile.Source, Donated.getOrNull()) to Donated.isFailure;
        }, {
            (Worth: Networth, Missed: Boolean) ->
            Profile.Worth = Worth;
            if (Missed) RetryLater(Profile);
        }, {
            Reason: String ->
            Profile.WorthProblem = Reason;
            RetryLater(Profile);
        });
    }

    private fun RetryLater(Profile: SkyBlockProfile) {
        Profile.RetryAt = System.currentTimeMillis() + RETRY_MILLIS;
    }

    fun <T> LoadMuseum(Name: String, Work: (WorthSource, JsonObject, JsonObject) -> T, OnLoaded: (T) -> Unit, OnFailed: (String) -> Unit) {
        Run({
            CACHE.invalidate(Name.lowercase());
            val Profile: SkyBlockProfile = Find(Name).Profiles.firstOrNull(SkyBlockProfile::Selected) ?: throw ProfileProblem("Couldn't find your selected profile.");
            val Donated: JsonObject = Museum(Profile.Source).getOrNull() ?: throw ProfileProblem("Your Museum isn't available. Turn on the Museum API in your SkyBlock settings.");
            Work(Profile.Source, Donated, FetchPublic(BAZAAR_URL, "Couldn't load the Bazaar prices."));
        }, OnLoaded, OnFailed);
    }

    fun LoadMarket(OnLoaded: (Market) -> Unit, OnFailed: (String) -> Unit) {
        Run({
            ItemLook.Prepare();
            Market(FetchPublic(BAZAAR_URL, "Couldn't load the Bazaar prices."), Prices().Prices);
        }, OnLoaded, OnFailed);
    }

    private fun <T> Run(Work: () -> T, OnLoaded: (T) -> Unit, OnFailed: (String) -> Unit) {
        Thread.ofVirtual().name("Jiggle Profile Loader").start {
            try {
                val Result: T = Work();
                Minecraft.getInstance().execute {
                    OnLoaded(Result);
                };
            } catch (Problem: Throwable) {
                val Reason: String = Explain(Problem);
                Minecraft.getInstance().execute {
                    OnFailed(Reason);
                };
            }
        };
    }

    private fun Find(Name: String): PlayerProfiles {
        CACHE.getIfPresent(Name.lowercase())?.let {
            Known: PlayerProfiles -> return Known;
        };
        if (!NAME.matches(Name)) throw ProfileProblem("That isn't a valid player name.");
        CheckedKey();
        val Result: PlayerProfiles = Fetch(Name);
        CACHE.put(Name.lowercase(), Result);
        return Result;
    }

    private fun Fetch(Name: String): PlayerProfiles {
        val Player: JsonObject = FindPlayer(Name);
        val PlayerID: String = Player.get("id").asString;
        val PlayerName: String = Player.get("name").asString;
        val Found: List<SkyBlockProfile> = ProfileParser.Profiles(FindProfiles(PlayerID), PlayerID, Tables ?: LoadTables());
        if (Found.isEmpty()) throw ProfileProblem(PlayerName + " has no SkyBlock profiles.");
        return PlayerProfiles(PlayerName, RankColor(PlayerID), Found);
    }

    private fun FindPlayer(Name: String): JsonObject {
        val Response: HttpResponse<String> = Send(HttpRequest.newBuilder(URI.create(PLAYER_URL + Name)));
        if (Response.statusCode() == NOT_FOUND) throw ProfileProblem("No player is called " + Name + ".");
        if (Response.statusCode() != OK) throw ProfileProblem("Mojang couldn't look up that name right now.");
        return Parse(Response);
    }

    private fun FindProfiles(PlayerID: String): JsonObject {
        return FetchWithKey(PROFILES_URL + PlayerID);
    }

    private fun CheckedKey(): String {
        val Key: String = PersonalViewerModule.Key.Value.trim();
        if (Key.isEmpty()) throw ProfileProblem("Add your Hypixel API key in Miscellaneous > Personal Viewer.");
        if (!KEY.matches(Key)) throw ProfileProblem("Your Hypixel API key isn't valid. Paste it again in Miscellaneous > Personal Viewer.");
        return Key;
    }

    private fun FetchWithKey(Address: String): JsonObject {
        val Response: HttpResponse<String> = Send(HttpRequest.newBuilder(URI.create(Address)).header(KEY_HEADER, CheckedKey()));
        when (Response.statusCode()) {
            OK -> return Parse(Response);
            FORBIDDEN -> throw ProfileProblem("Hypixel didn't accept your API key.");
            TOO_MANY -> throw ProfileProblem("Too many lookups. Try again in " + Response.headers().firstValue(RESET_HEADER).orElse(DEFAULT_RESET) + "s.");
            else -> throw ProfileProblem("Hypixel's API answered with error " + Response.statusCode() + ".");
        }
    }

    private fun RankColor(PlayerID: String): String {
        return try {
            NameStyle.RankColor(JsonUtil.Branch(FetchWithKey(RANK_URL + PlayerID), "player") ?: JsonObject());
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not load a rank: {}", Describe(Problem));
            NameStyle.NO_RANK;
        };
    }

    private fun Museum(Source: WorthSource): Result<JsonObject?> {
        val ProfileID: String = Source.ProfileID ?: return Result.success(null);
        return runCatching {
            JsonUtil.Branch(FetchWithKey(MUSEUM_URL + ProfileID), "members", Source.PlayerID);
        }.onFailure {
            Problem: Throwable -> JiggleClient.LOGGER.warn("Could not load a museum: {}", Describe(Problem));
        };
    }

    private fun Prices(): NetworthCalculator {
        return SharedPrices(System.nanoTime());
    }

    @Synchronized
    private fun SharedPrices(AskedAt: Long): NetworthCalculator {
        val Known: NetworthCalculator? = Calculator;
        if (Known != null && System.currentTimeMillis() - PricedAt < PRICE_MILLIS) return Known;
        PriceProblem?.let {
            Problem: Throwable -> if (PriceFailedAt - AskedAt > 0L) throw Problem;
        };
        try {
            return LoadPrices();
        } catch (Problem: Throwable) {
            PriceProblem = Problem;
            PriceFailedAt = System.nanoTime();
            throw Problem;
        }
    }

    private fun LoadPrices(): NetworthCalculator {
        val ItemList: JsonObject = Items ?: FetchPublic(ITEMS_URL, "Couldn't load the item list from Hypixel.");
        val Loaded: NetworthCalculator = NetworthCalculator(PriceTable(FetchPublic(PRICES_URL, "Couldn't load the item prices."), ItemList));
        Items = ItemList;
        Calculator = Loaded;
        PricedAt = System.currentTimeMillis();
        return Loaded;
    }

    private fun FetchPublic(Address: String, Failure: String): JsonObject {
        val Response: HttpResponse<String> = Send(HttpRequest.newBuilder(URI.create(Address)));
        if (Response.statusCode() != OK) throw ProfileProblem(Failure);
        return Parse(Response);
    }

    private fun LoadTables(): List<SkillTable> {
        val Loaded: List<SkillTable> = ProfileParser.Tables(FetchPublic(SKILLS_URL, "Couldn't load the skill levels from Hypixel."));
        Tables = Loaded;
        return Loaded;
    }

    private fun Send(Request: HttpRequest.Builder): HttpResponse<String> {
        return DownloadUtil.Send(HTTP, Request.header("User-Agent", "Minecraft-Mod").GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private fun Parse(Response: HttpResponse<String>): JsonObject {
        return JsonParser.parseString(Response.body()).asJsonObject;
    }

    private fun Describe(Problem: Throwable): String {
        return if (Problem is IOException || Problem is ProfileProblem) Problem.toString() else Problem.javaClass.name;
    }

    private fun Explain(Problem: Throwable): String {
        if (Problem is ProfileProblem) return Problem.message ?: "";
        JiggleClient.LOGGER.warn("Could not load a profile: {}", Describe(Problem));
        return if (Problem is IOException) "Couldn't reach the API. Check your connection." else "Couldn't read that profile.";
    }
}
