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
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

private class Download(val File: Path, val Number: Version);

object Updater {
    private const val STAGED: String = ".update";
    private const val BACKUP: String = "JiggleClient.jar.backup";
    private const val METADATA: String = "fabric.mod.json";
    private const val SWAP: String = "Wait-Process -Id \$env:JIGGLE_PID -ErrorAction SilentlyContinue; for (\$i = 0; \$i -lt 60; \$i++) { try { [IO.File]::Delete(\$env:JIGGLE_BACKUP); [IO.File]::Move(\$env:JIGGLE_OLD, \$env:JIGGLE_BACKUP); break } catch { Start-Sleep -Milliseconds 500 } }; if (-not [IO.File]::Exists(\$env:JIGGLE_OLD)) { try { [IO.File]::Move(\$env:JIGGLE_NEW, \$env:JIGGLE_TARGET) } catch { [IO.File]::Move(\$env:JIGGLE_BACKUP, \$env:JIGGLE_OLD) } }";
    private val FILE_NAME: Regex = Regex("JiggleClient-[\\w.+-]+\\.jar");
    private val Busy: AtomicBoolean = AtomicBoolean(false);

    @Volatile
    private var Waiting: Download? = null;
    private var CancelSwap: (() -> Unit)? = null;

    fun Start() {
        try {
            val Installed: Path = Installed() ?: return;
            val Newest: Download = Leftovers(Installed).mapNotNull(::KeepFitting).maxByOrNull(Download::Number) ?: return;
            Prepare(Newest, Installed);
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not finish the last update", Problem);
        }
    }

    fun Run() {
        if (!Busy.compareAndSet(false, true)) return ChatUtil.Send("Already checking for an update.");
        ChatUtil.Send("Checking GitHub for an update.");
        Thread.ofVirtual().name("Jiggle Updater").start {
            val Result: String = try {
                Update();
            } catch (Problem: Exception) {
                JiggleClient.LOGGER.warn("Could not update", Problem);
                Explain(Problem);
            } finally {
                Busy.set(false);
            };
            Minecraft.getInstance().execute {
                ChatUtil.Send(Result);
            };
        };
    }

    fun Downloaded(Number: String): Boolean {
        val Ready: Download = Waiting ?: return false;
        return Version.parse(Number) <= Ready.Number;
    }

    private fun Update(): String {
        val Installed: Path = Installed() ?: return "Updating only works when Jiggle Client runs from its jar.";
        val Found: Release = ReleaseSource.Latest() ?: return "There are no releases for your Minecraft version yet.";
        val Number: Version = Version.parse(Found.Version);
        val Ready: Download? = Waiting;
        if (Ready != null && Number <= Ready.Number) return "v" + Ready.Number.friendlyString + " is already downloaded and installs when you close your game.";
        if (Number <= Current()) return "You're up to date. The latest release is v" + Found.Version + ".";
        if (!FILE_NAME.matches(Found.File)) throw UpdateProblem("the file name " + Found.File + " isn't right");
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
        Prepare(Download(New, Number), Installed);
        return "Downloaded v" + Found.Version + ", restart your game to complete.";
    }

    private fun Explain(Problem: Exception): String {
        return when (Problem) {
            is UpdateProblem -> "Couldn't update: " + Problem.message + ".";
            is FileSystemException -> "Couldn't save the update in your mods folder.";
            is IOException -> "Couldn't reach GitHub. Check your connection.";
            else -> "Couldn't read GitHub's answer. Try again later.";
        };
    }

    private fun Prepare(Next: Download, Installed: Path) {
        val Last: Download? = Waiting;
        val CancelLast: (() -> Unit)? = CancelSwap;
        CancelSwap = SwapOnExit(Next.File, Installed);
        Waiting = Next;
        CancelLast?.invoke();
        if (Last != null && Last.File != Next.File) Last.File.toFile().delete();
    }

    private fun Check(New: Path, Found: Release) {
        val Hash: String = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(New)));
        if (!Found.Hash.equals(Hash, true)) throw UpdateProblem("the download is damaged");
        val Inside: String = ReadVersion(New);
        if (Version.parse(Inside).compareTo(Version.parse(Found.Version)) != 0) throw UpdateProblem("release v" + Found.Version + " contains v" + Inside);
    }

    private fun ReadVersion(Jar: Path): String {
        return JsonUtil.Text(ReadMetadata(Jar), "version") ?: throw UpdateProblem("the download has no version");
    }

    private fun ReadMetadata(Jar: Path): JsonObject {
        ZipFile(Jar.toFile()).use {
            Archive: ZipFile ->
            val Entry: ZipEntry = Archive.getEntry(METADATA) ?: throw UpdateProblem("the download isn't a mod");
            val Data: JsonObject = JsonParser.parseString(Archive.getInputStream(Entry).readBytes().decodeToString()).asJsonObject;
            if (JsonUtil.Text(Data, "id") != JiggleClient.MOD_ID) throw UpdateProblem("the download isn't Jiggle Client");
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

    private fun KeepFitting(New: Path): Download? {
        try {
            val Number: Version = Version.parse(ReadVersion(New));
            if (Number > Current() && Requirements.Missing(ReadMetadata(New)).isEmpty()) return Download(New, Number);
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not read the leftover update {}", New.fileName, Problem);
        }
        New.toFile().delete();
        return null;
    }

    private fun Leftovers(Installed: Path): List<Path> {
        return Files.list(Installed.parent).use {
            Found: Stream<Path> -> Found.filter {
                File: Path -> File.fileName.toString().endsWith(STAGED) && FILE_NAME.matches(File.fileName.toString().removeSuffix(STAGED));
            }.toList();
        };
    }

    private fun SwapOnExit(New: Path, Installed: Path): () -> Unit {
        val Backup: Path = Installed.resolveSibling(BACKUP);
        val Target: Path = Installed.resolveSibling(New.fileName.toString().removeSuffix(STAGED));
        if (!System.getProperty("os.name").startsWith("Windows")) {
            val Swap: Thread = Thread {
                Files.move(Installed, Backup, StandardCopyOption.REPLACE_EXISTING);
                Files.move(New, Target);
            };
            Runtime.getRuntime().addShutdownHook(Swap);
            return {
                Runtime.getRuntime().removeShutdownHook(Swap);
            };
        }
        val Helper: ProcessBuilder = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-Command", SWAP)
            .redirectOutput(ProcessBuilder.Redirect.DISCARD)
            .redirectError(ProcessBuilder.Redirect.DISCARD);
        Helper.environment()["JIGGLE_PID"] = ProcessHandle.current().pid().toString();
        Helper.environment()["JIGGLE_NEW"] = New.toString();
        Helper.environment()["JIGGLE_OLD"] = Installed.toString();
        Helper.environment()["JIGGLE_TARGET"] = Target.toString();
        Helper.environment()["JIGGLE_BACKUP"] = Backup.toString();
        val Running: Process = Helper.start();
        return Running::destroy;
    }
}