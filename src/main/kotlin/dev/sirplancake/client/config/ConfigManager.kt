package dev.sirplancake.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.hud.EditGrid;
import dev.sirplancake.client.hud.HUDElement;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.ModuleManager;
import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import dev.sirplancake.client.util.ChatUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

object ConfigManager {
    private const val MODULES: String = "modules";
    private const val HUD: String = "hud";
    private const val ENABLED: String = "enabled";
    private const val X: String = "x";
    private const val Y: String = "y";
    private const val SIZE: String = "size";
    private const val RETRY_TICKS: Int = 100;
    private const val OLD_MESSAGES: String = "dungeon_messages";
    private val MESSAGE_SWITCHES: Map<String, List<String>> = mapOf("score_message" to listOf("score_270", "score_300"), "crypts_message" to listOf("crypts"), "prince_message" to listOf("prince"), "leap_message" to listOf("leaps"), "mimic_message" to listOf("mimic"), "bear_message" to listOf("bear"), "melody_message" to listOf("melody"));
    private val FILE: Path = FabricLoader.getInstance().configDir.resolve(JiggleClient.MOD_ID + ".json");
    private val BROKEN_FILE: Path = FILE.resolveSibling(JiggleClient.MOD_ID + ".broken.json");
    private val OLD_KEY_FILE: Path = FILE.resolveSibling(JiggleClient.MOD_ID + "-api-key.txt");
    private val GSON: Gson = GsonBuilder().setPrettyPrinting().create();
    private var Saved: String = "";
    private var Broken: Boolean = false;
    private var Lost: Boolean = false;
    private var Failed: Boolean = false;
    private var RetryTicks: Int = 0;

    fun Register() {
        Load();
        Saved = Snapshot();
        MoveOldKey();
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientLifecycleEvents.CLIENT_STOPPING.register {
            _: Minecraft -> SaveIfChanged();
        };
    }

    private fun Tick(Game: Minecraft) {
        if (RetryTicks > 0) RetryTicks-- else SaveIfChanged();
        if (Lost && Game.player != null) Announce();
    }

    private fun Load() {
        if (!Files.exists(FILE)) return;
        val Root: JsonObject = ReadFile() ?: return;
        val Modules: JsonObject? = Section(Root, MODULES);
        val Elements: JsonObject? = Section(Root, HUD);
        Modules?.let(::SplitMessages);
        ModuleManager.MODULES.forEach {
            Module: Module -> ReadModule(Module, Section(Modules, Module.ID));
        };
        if (Elements != null) ReadSettings(HUD, listOf(EditGrid.Chosen), Elements);
        HUDManager.ELEMENTS.forEach {
            Element: HUDElement -> ReadElement(Element, Section(Elements, Element.ID));
        };
    }

    private fun ReadFile(): JsonObject? {
        try {
            return JsonParser.parseString(Files.readString(FILE)).asJsonObject;
        } catch (Problem: Exception) {
            MarkBroken();
            JiggleClient.LOGGER.warn("Could not load the config: {}", Problem.javaClass.simpleName);
            return null;
        }
    }

    private fun Section(Parent: JsonObject?, Name: String): JsonObject? {
        val Found: JsonElement = Parent?.get(Name) ?: return null;
        if (Found is JsonObject) return Found;
        ReportBroken(Name);
        return null;
    }

    private fun ReportBroken(Name: String) {
        MarkBroken();
        JiggleClient.LOGGER.warn("Could not load {} from the config, using the default", Name);
    }

    private fun MarkBroken() {
        Broken = true;
        Lost = true;
    }

    private fun Announce() {
        Lost = false;
        ChatUtil.Send("Some of your settings couldn't be loaded and are back to default.");
    }

    private fun SplitMessages(Modules: JsonObject) {
        val Old: JsonObject = Section(Modules, OLD_MESSAGES) ?: return;
        val WasEnabled: Boolean = ReadFlag(OLD_MESSAGES, Old, ENABLED, false);
        MESSAGE_SWITCHES.filterKeys {
            ID: String -> !Modules.has(ID);
        }.forEach {
            Entry: Map.Entry<String, List<String>> ->
            val Data: JsonObject = Old.deepCopy();
            Data.addProperty(ENABLED, WasEnabled && Entry.value.any {
                Key: String -> ReadFlag(OLD_MESSAGES, Old, Key, true);
            });
            Modules.add(Entry.key, Data);
        };
    }

    private fun MoveOldKey() {
        if (!Files.exists(OLD_KEY_FILE)) return;
        try {
            if (PersonalViewerModule.Key.Value.isEmpty()) PersonalViewerModule.Key.Value = Files.readString(OLD_KEY_FILE).trim();
            Saved = "";
            SaveIfChanged();
            if (!Failed && Files.readString(FILE) == Saved) Files.delete(OLD_KEY_FILE);
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not move the API key into the config", Problem);
        }
    }

    private fun SaveIfChanged() {
        val Current: String = Snapshot();
        if (Current == Saved) return;
        try {
            val Temporary: Path = FILE.resolveSibling(FILE.fileName.toString() + ".tmp");
            Files.createDirectories(FILE.parent);
            Files.writeString(Temporary, Current, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE, StandardOpenOption.DSYNC);
            if (Broken) KeepBroken();
            Files.move(Temporary, FILE, StandardCopyOption.ATOMIC_MOVE);
            Saved = Current;
            Failed = false;
        } catch (Problem: Exception) {
            if (!Failed) JiggleClient.LOGGER.warn("Could not save the config", Problem);
            Failed = true;
            RetryTicks = RETRY_TICKS;
        }
    }

    private fun KeepBroken() {
        if (Files.exists(FILE)) Files.copy(FILE, BROKEN_FILE, StandardCopyOption.REPLACE_EXISTING);
        Broken = false;
        JiggleClient.LOGGER.warn("Kept the old config as {}", BROKEN_FILE.fileName);
    }

    private fun Snapshot(): String {
        val Root: JsonObject = JsonObject();
        val Modules: JsonObject = JsonObject();
        val Elements: JsonObject = JsonObject();
        ModuleManager.MODULES.forEach {
            Module: Module -> Modules.add(Module.ID, WriteModule(Module));
        };
        HUDManager.ELEMENTS.forEach {
            Element: HUDElement -> Elements.add(Element.ID, WriteElement(Element));
        };
        Root.add(MODULES, Modules);
        Root.add(HUD, WriteSettings(listOf(EditGrid.Chosen), Elements));
        return GSON.toJson(Root);
    }

    private fun ReadModule(Module: Module, Data: JsonObject?) {
        if (Data == null) return;
        Module.Enabled = ReadFlag(Module.ID, Data, ENABLED, Module.Enabled);
        ReadSettings(Module.ID, Module.Stored, Data);
    }

    private fun ReadFlag(Owner: String, Data: JsonObject, Key: String, Default: Boolean): Boolean {
        val Option: BooleanSetting = BooleanSetting(Key, Default);
        ReadSettings(Owner, listOf(Option), Data);
        return Option.Value;
    }

    private fun ReadSettings(Owner: String, Options: List<Setting<*>>, Data: JsonObject) {
        Options.forEach {
            Stored: Setting<*> -> ReadValue(Owner, Stored.Key, Data, Stored::Read);
        };
    }

    private fun ReadValue(Owner: String, Key: String, Data: JsonObject, Read: (JsonElement) -> Unit) {
        val Value: JsonElement = Data.get(Key) ?: return;
        try {
            Read(Value);
        } catch (_: Exception) {
            ReportBroken(Owner + "." + Key);
        }
    }

    private fun ReadPosition(Value: JsonElement): Double {
        val Position: Double = Value.asDouble;
        require(Position.isFinite());
        return Position;
    }

    private fun WriteSettings(Options: List<Setting<*>>, Data: JsonObject): JsonObject {
        Options.forEach {
            Stored: Setting<*> -> Data.add(Stored.Key, Stored.Write());
        };
        return Data;
    }

    private fun WriteModule(Module: Module): JsonObject {
        val Data: JsonObject = JsonObject();
        Data.addProperty(ENABLED, Module.Enabled);
        return WriteSettings(Module.Stored, Data);
    }

    private fun ReadElement(Element: HUDElement, Data: JsonObject?) {
        if (Data == null) return;
        ReadValue(Element.ID, X, Data) {
            Value: JsonElement -> Element.X = ReadPosition(Value);
        };
        ReadValue(Element.ID, Y, Data) {
            Value: JsonElement -> Element.Y = ReadPosition(Value);
        };
        ReadValue(Element.ID, SIZE, Data) {
            Value: JsonElement -> Element.Size = Value.asInt;
        };
    }

    private fun WriteElement(Element: HUDElement): JsonObject {
        val Data: JsonObject = JsonObject();
        Data.addProperty(X, Element.X);
        Data.addProperty(Y, Element.Y);
        Data.addProperty(SIZE, Element.Size);
        return Data;
    }
}
