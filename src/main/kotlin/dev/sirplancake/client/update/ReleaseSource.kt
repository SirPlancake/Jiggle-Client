package dev.sirplancake.client.update;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.util.JsonUtil;
import net.minecraft.SharedConstants;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

class Release(val Version: String, val File: String, val Hash: String);

object ReleaseSource {
    private const val RELEASES: String = "https://github.com/SirPlancake/Jiggle-Client/releases/";
    private const val LATEST: String = "latest/download/update.json";
    private const val AGENT: String = "Minecraft-Mod-Updater";
    private const val VERSION_PARTS: Int = 2;
    private const val OK: Int = 200;
    private const val NOT_FOUND: Int = 404;
    private const val STALL_SECONDS: Long = 30L;
    private val HTTP: HttpClient by lazy {
        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build();
    };

    fun Latest(): Release? {
        val Text: ByteArrayOutputStream = ByteArrayOutputStream();
        val Status: Int = Fetch(LATEST, Text);
        if (Status == NOT_FOUND) return null;
        if (Status != OK) throw IOException("GitHub answered " + Status);
        return Parse(Text.toString(Charsets.UTF_8));
    }

    fun Download(Found: Release, Target: Path) {
        val Address: String = "download/v" + Encode(Found.Version) + "/" + Encode(Found.File);
        val Status: Int = Files.newOutputStream(Target).use {
            File: OutputStream -> Fetch(Address, File);
        };
        if (Status != OK) throw IOException("GitHub answered " + Status);
    }

    private fun Fetch(Address: String, Target: OutputStream): Int {
        val HeardAt: AtomicLong = AtomicLong(System.nanoTime());
        val Answer: CompletableFuture<HttpResponse<Void>> = HTTP.sendAsync(Request(Address), HttpResponse.BodyHandlers.ofByteArrayConsumer {
            Part: Optional<ByteArray> ->
            HeardAt.set(System.nanoTime());
            Part.ifPresent(Target::write);
        });
        try {
            while (!Finished(Answer)) {
                if (System.nanoTime() - HeardAt.get() > TimeUnit.SECONDS.toNanos(STALL_SECONDS)) throw IOException("GitHub stopped answering");
            }
            return Answer.get().statusCode();
        } catch (Problem: ExecutionException) {
            throw Problem.cause ?: Problem;
        } finally {
            Answer.cancel(true);
        }
    }

    private fun Finished(Answer: CompletableFuture<HttpResponse<Void>>): Boolean {
        try {
            Answer.get(1L, TimeUnit.SECONDS);
            return true;
        } catch (_: TimeoutException) {
            return false;
        }
    }

    private fun Encode(Text: String): String {
        return URLEncoder.encode(Text, Charsets.UTF_8);
    }

    private fun Request(Address: String): HttpRequest {
        return HttpRequest.newBuilder(URI.create(RELEASES + Address)).header("User-Agent", AGENT).build();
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