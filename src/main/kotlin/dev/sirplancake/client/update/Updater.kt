package dev.sirplancake.client.update;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.JsonUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.client.Minecraft;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

object Updater {
    private const val STAGED: String = ".update";
    private const val BACKUP: String = "JiggleClient.jar.backup";
    private const val METADATA: String = "fabric.mod.json";
    private const val SWAP: String = "Wait-Process -Id \$env:JIGGLE_PID -ErrorAction SilentlyContinue; for (\$i = 0; \$i -lt 60; \$i++) { try { [IO.File]::Delete(\$env:JIGGLE_BACKUP); [IO.File]::Move(\$env:JIGGLE_OLD, \$env:JIGGLE_BACKUP); break } catch { Start-Sleep -Milliseconds 500 } }; if (-not [IO.File]::Exists(\$env:JIGGLE_OLD)) { try { [IO.File]::Move(\$env:JIGGLE_NEW, \$env:JIGGLE_TARGET) } catch { [IO.File]::Move(\$env:JIGGLE_BACKUP, \$env:JIGGLE_OLD) } }";
    private val FILE_NAME: Regex = Regex("JiggleClient-[\\w.+-]+\\.jar");
    private val Busy: AtomicBoolean = AtomicBoolean(false);

    @Volatile
    private var Waiting: String? = null;

    fun Start() {
        try {
            val Installed: Path = Installed() ?: return;
            val New: Path = Waiting(Installed) ?: return;
            if (Version.parse(ReadVersion(New)) <= Current()) {
                Files.delete(New);
                return;
            }
            SwapOnExit(New, Installed);
            Waiting = ReadVersion(New);
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not finish the last update", Problem);
        }
    }

    fun Run() {
        val Ready: String? = Waiting;
        if (Ready != null) return ChatUtil.Send("v" + Ready + " is already downloaded, restart your game to complete.");
        if (!Busy.compareAndSet(false, true)) return ChatUtil.Send("Already checking for an update.");
        ChatUtil.Send("Checking GitHub for an update.");
        Thread.ofVirtual().name("Jiggle Updater").start {
            val Result: String = try {
                Update();
            } catch (Problem: Exception) {
                JiggleClient.LOGGER.warn("Could not update", Problem);
                "Couldn't update: " + (Problem.message ?: "unknown problem") + ".";
            } finally {
                Busy.set(false);
            };
            Minecraft.getInstance().execute {
                ChatUtil.Send(Result);
            };
        };
    }

    private fun Update(): String {
        val Installed: Path = Installed() ?: return "Updating only works when Jiggle Client runs from its jar.";
        val Found: Release = ReleaseSource.Latest() ?: return "There are no releases for your Minecraft version yet.";
        if (Version.parse(Found.Version) <= Current()) return "You're up to date. The latest release is v" + Found.Version + ".";
        if (!FILE_NAME.matches(Found.File)) throw IOException("the file name " + Found.File + " isn't right");
        val New: Path = Installed.resolveSibling(Found.File + STAGED);
        val Missing: List<String> = try {
            ReleaseSource.Download(Found, New);
            Check(New, Found);
            Requirements.Missing(ReadMetadata(New));
        } catch (Problem: Exception) {
            Files.deleteIfExists(New);
            throw Problem;
        }
        if (Missing.isNotEmpty()) {
            Files.delete(New);
            return "v" + Found.Version + " needs " + Missing.joinToString(" and ") + ", so update that first.";
        }
        SwapOnExit(New, Installed);
        Waiting = Found.Version;
        return "Downloaded v" + Found.Version + ", restart your game to complete.";
    }

    private fun Check(New: Path, Found: Release) {
        val Hash: String = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(New)));
        if (!Found.Hash.equals(Hash, true)) throw IOException("the download is damaged");
        val Inside: String = ReadVersion(New);
        if (Version.parse(Inside).compareTo(Version.parse(Found.Version)) != 0) throw IOException("release v" + Found.Version + " contains v" + Inside);
    }

    private fun ReadVersion(Jar: Path): String {
        return JsonUtil.Text(ReadMetadata(Jar), "version") ?: throw IOException("the download has no version");
    }

    private fun ReadMetadata(Jar: Path): JsonObject {
        ZipFile(Jar.toFile()).use {
            Archive: ZipFile ->
            val Entry: ZipEntry = Archive.getEntry(METADATA) ?: throw IOException("the download isn't a mod");
            val Data: JsonObject = JsonParser.parseString(Archive.getInputStream(Entry).readBytes().decodeToString()).asJsonObject;
            if (JsonUtil.Text(Data, "id") != JiggleClient.MOD_ID) throw IOException("the download isn't Jiggle Client");
            return Data;
        }
    }

    private fun Container(): ModContainer {
        return FabricLoader.getInstance().getModContainer(JiggleClient.MOD_ID).get();
    }

    private fun Current(): Version {
        return Container().metadata.version;
    }

    private fun Installed(): Path? {
        val Origin: ModOrigin = Container().origin;
        if (Origin.kind != ModOrigin.Kind.PATH) return null;
        return Origin.paths.singleOrNull {
            File: Path -> Files.isRegularFile(File) && File.toString().endsWith(".jar");
        }?.toAbsolutePath();
    }

    private fun Waiting(Installed: Path): Path? {
        return Files.list(Installed.parent).use {
            Found: Stream<Path> -> Found.filter {
                File: Path -> File.fileName.toString().endsWith(STAGED) && FILE_NAME.matches(File.fileName.toString().removeSuffix(STAGED));
            }.findFirst().orElse(null);
        };
    }

    private fun SwapOnExit(New: Path, Installed: Path) {
        val Backup: Path = Installed.resolveSibling(BACKUP);
        val Target: Path = Installed.resolveSibling(New.fileName.toString().removeSuffix(STAGED));
        if (!System.getProperty("os.name").startsWith("Windows")) {
            Runtime.getRuntime().addShutdownHook(Thread {
                Files.move(Installed, Backup, StandardCopyOption.REPLACE_EXISTING);
                Files.move(New, Target);
            });
            return;
        }
        val Helper: ProcessBuilder = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", SWAP)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD);
        Helper.environment()["JIGGLE_PID"] = ProcessHandle.current().pid().toString();
        Helper.environment()["JIGGLE_NEW"] = New.toString();
        Helper.environment()["JIGGLE_OLD"] = Installed.toString();
        Helper.environment()["JIGGLE_TARGET"] = Target.toString();
        Helper.environment()["JIGGLE_BACKUP"] = Backup.toString();
        Helper.start();
    }
}