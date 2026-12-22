package dev.sirplancake.client.update;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.util.JsonUtil;
import net.minecraft.SharedConstants;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;

class Release(val Version: String, val File: String, val Hash: String);

object ReleaseSource {
    private const val RELEASES: String = "https://github.com/SirPlancake/Jiggle-Client/releases/";
    private const val LATEST: String = "latest/download/update.json";
    private const val AGENT: String = "Minecraft-Mod-Updater";
    private const val VERSION_PARTS: Int = 2;
    private const val OK: Int = 200;
    private const val NOT_FOUND: Int = 404;
    private const val TIMEOUT_SECONDS: Long = 90L;
    private val HTTP: HttpClient by lazy {
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
    };

    fun Latest(): Release? {
        val Response: HttpResponse<String> = HTTP.send(Request(LATEST), HttpResponse.BodyHandlers.ofString());
        if (Response.statusCode() == NOT_FOUND) return null;
        if (Response.statusCode() != OK) throw IOException("GitHub answered " + Response.statusCode());
        return Parse(Response.body());
    }

    fun Download(Found: Release, Target: Path) {
        val Address: String = "download/v" + Encode(Found.Version) + "/" + Encode(Found.File);
        val Response: HttpResponse<Path> = HTTP.send(Request(Address), HttpResponse.BodyHandlers.ofFile(Target));
        if (Response.statusCode() != OK) throw IOException("GitHub answered " + Response.statusCode());
    }

    private fun Encode(Text: String): String {
        return URLEncoder.encode(Text, Charsets.UTF_8);
    }

    private fun Request(Address: String): HttpRequest {
        return HttpRequest.newBuilder(URI.create(RELEASES + Address)).timeout(Duration.ofSeconds(TIMEOUT_SECONDS)).header("User-Agent", AGENT).build();
    }

    private fun Parse(Text: String): Release? {
        val Root: JsonObject = JsonParser.parseString(Text).asJsonObject;
        val Build: JsonObject = Root.getAsJsonObject("builds")?.getAsJsonObject(GameVersion()) ?: return null;
        return Release(Field(Root, "version"), Field(Build, "file"), Field(Build, "sha256"));
    }

    private fun GameVersion(): String {
        return SharedConstants.getCurrentVersion().name().split(".").take(VERSION_PARTS).joinToString(".");
    }

    private fun Field(Root: JsonObject, Name: String): String {
        return JsonUtil.Text(Root, Name) ?: throw IOException("the release has no " + Name);
    }
}