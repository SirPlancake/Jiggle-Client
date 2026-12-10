package dev.sirplancake.client.update;

import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.ThemeUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.minecraft.network.chat.Component;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

object VersionChecker {
    private const val LATEST_RELEASE_URL: String = "https://api.github.com/repos/SirPlancake/Jiggle-Client/releases/latest";
    private val INTERVAL: Duration = Duration.ofSeconds(75);
    private val HTTP: HttpClient by lazy {
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    };
    private val CURRENT: Version = FabricLoader.getInstance().getModContainer(JiggleClient.MOD_ID).get().metadata.version;

    @Volatile
    private var Latest: String? = null;

    fun Start() {
        Thread.ofVirtual().name("Jiggle Version Checker").start {
            while (true) {
                Check();
                Thread.sleep(INTERVAL);
            }
        };
    }

    fun Status(): Component {
        val Installed: String = "v" + CURRENT.friendlyString;
        val Found: String = Latest ?: return Component.literal(Installed);
        if (Found == CURRENT.friendlyString) return Component.literal(Installed + " (").append(Component.literal("Up to Date").withColor(ThemeUtil.LATEST)).append(")");
        return Component.empty()
            .append(Component.literal(Installed).withColor(ThemeUtil.OUTDATED))
            .append(" → ")
            .append(Component.literal("v" + Found).withColor(ThemeUtil.LATEST));
    }

    private fun Check() {
        try {
            FindNewer();
        } catch (Error: Exception) {
            JiggleClient.LOGGER.warn("Could not check for updates: {}", Error.toString());
        }
    }

    private fun FindNewer() {
        val Request: HttpRequest = HttpRequest.newBuilder(URI.create(LATEST_RELEASE_URL)).header("User-Agent", "Minecraft-Mod-Updater").build();
        val Response: HttpResponse<String> = HTTP.send(Request, HttpResponse.BodyHandlers.ofString());
        if (Response.statusCode() == 404) {
            Latest = CURRENT.friendlyString;
            return;
        }
        check(Response.statusCode() == 200) {
            "GitHub answered " + Response.statusCode();
        };
        val Number: String = JsonParser.parseString(Response.body()).asJsonObject.get("tag_name").asString.removePrefix("v");
        Latest = if (Version.parse(Number) > CURRENT) Number else CURRENT.friendlyString;
    }
}
