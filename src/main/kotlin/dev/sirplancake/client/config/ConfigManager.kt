package dev.sirplancake.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.hud.HUDElement;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.ModuleManager;
import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

object ConfigManager {
    private const val MODULES: String = "modules";
    private const val HUD: String = "hud";
    private const val ENABLED: String = "enabled";
    private const val X: String = "x";
    private const val Y: String = "y";
    private const val SIZE: String = "size";
    private const val OLD_MESSAGES: String = "dungeon_messages";
    private val MESSAGE_SWITCHES: Map<String, List<String>> = mapOf("score_message" to listOf("score_270", "score_300"), "crypts_message" to listOf("crypts"), "prince_message" to listOf("prince"), "leap_message" to listOf("leaps"), "mimic_message" to listOf("mimic"), "bear_message" to listOf("bear"), "melody_message" to listOf("melody"));
    private val FILE: Path = FabricLoader.getInstance().configDir.resolve(JiggleClient.MOD_ID + ".json");
    private val OLD_KEY_FILE: Path = FILE.resolveSibling(JiggleClient.MOD_ID + "-api-key.txt");
    private val GSON: Gson = GsonBuilder().setPrettyPrinting().create();
    private var Saved: String = "";

    fun Register() {
        Load();
        Saved = Snapshot();
        MoveOldKey();
        ClientTickEvents.END_CLIENT_TICK.register {
            _: Minecraft -> SaveIfChanged();
        };
    }

    private fun Load() {
        if (!Files.exists(FILE)) return;
        try {
            val Root: JsonObject = JsonParser.parseString(Files.readString(FILE)).asJsonObject;
            Root.getAsJsonObject(MODULES)?.let(::SplitMessages);
            ModuleManager.MODULES.forEach {
                Module: Module -> ReadModule(Module, Root.getAsJsonObject(MODULES)?.getAsJsonObject(Module.ID));
            };
            HUDManager.ELEMENTS.forEach {
                Element: HUDElement -> ReadElement(Element, Root.getAsJsonObject(HUD)?.getAsJsonObject(Element.ID));
            };
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not load the config", Problem);
        }
    }

    private fun SplitMessages(Modules: JsonObject) {
        val Old: JsonObject = Modules.getAsJsonObject(OLD_MESSAGES) ?: return;
        val WasEnabled: Boolean = Old.get(ENABLED)?.asBoolean ?: false;
        MESSAGE_SWITCHES.filterKeys {
            ID: String -> !Modules.has(ID);
        }.forEach {
            Entry: Map.Entry<String, List<String>> ->
            val Data: JsonObject = Old.deepCopy();
            Data.addProperty(ENABLED, WasEnabled && Entry.value.any {
                Key: String -> Old.get(Key)?.asBoolean ?: true;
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
            if (Files.readString(FILE) == Saved) Files.delete(OLD_KEY_FILE);
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not move the API key into the config", Problem);
        }
    }

    private fun SaveIfChanged() {
        val Current: String = Snapshot();
        if (Current == Saved) return;
        Saved = Current;
        try {
            val Temporary: Path = FILE.resolveSibling(FILE.fileName.toString() + ".tmp");
            Files.createDirectories(FILE.parent);
            Files.writeString(Temporary, Current);
            Files.move(Temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not save the config", Problem);
        }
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
        Root.add(HUD, Elements);
        return GSON.toJson(Root);
    }

    private fun ReadModule(Module: Module, Data: JsonObject?) {
        if (Data == null) return;
        Data.get(ENABLED)?.let {
            Value: JsonElement -> Module.Enabled = Value.asBoolean;
        };
        ReadSettings(Module.Stored, Data);
    }

    private fun ReadSettings(Options: List<Setting<*>>, Data: JsonObject) {
        Options.forEach {
            Stored: Setting<*> -> Data.get(Stored.Key)?.let(Stored::Read);
        };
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
        Element.X = Data.get(X)?.asDouble ?: Element.X;
        Element.Y = Data.get(Y)?.asDouble ?: Element.Y;
        Element.Size = Data.get(SIZE)?.asInt ?: Element.Size;
    }

    private fun WriteElement(Element: HUDElement): JsonObject {
        val Data: JsonObject = JsonObject();
        Data.addProperty(X, Element.X);
        Data.addProperty(Y, Element.Y);
        Data.addProperty(SIZE, Element.Size);
        return Data;
    }
}
