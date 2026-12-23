package dev.sirplancake.client.hud.chat;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

object ChatHistory {
    private const val LONG_AGO: Int = 1_000_000;
    private const val DIVIDER: String = "Earlier messages";
    private val FILE: Path = FabricLoader.getInstance().configDir.resolve(JiggleClient.MOD_ID + "-chat.json");

    private var Loaded: Boolean = false;
    private var Messages: List<GuiMessage> = listOf();
    private var Held: List<GuiMessage> = listOf();

    fun Register() {
        ClientLifecycleEvents.CLIENT_STOPPING.register {
            _: Minecraft -> Save();
        };
    }

    private fun Keeps(): Boolean {
        return CustomChatModule.Enabled && CustomChatModule.KeepHistory.Value;
    }

    @JvmStatic
    fun Limit(Vanilla: Int): Int {
        return if (CustomChatModule.Enabled) maxOf(Vanilla, CustomChatModule.History.Value) else Vanilla;
    }

    @JvmStatic
    fun Hold(Shown: List<GuiMessage>, Leaving: Boolean) {
        Held = if (Leaving && Keeps()) Shown.toList() else listOf();
        if (Leaving) Save();
    }

    @JvmStatic
    fun Restore(Shown: MutableList<GuiMessage>) {
        if (Shown.isEmpty()) Shown.addAll(Held.map(::Aged));
        Held = listOf();
    }

    fun Load(Shown: MutableList<GuiMessage>): Boolean {
        Messages = Shown;
        if (Loaded || !Keeps()) return false;
        Loaded = true;
        if (!Files.exists(FILE)) return false;
        try {
            val Older: List<GuiMessage> = JsonParser.parseString(Files.readString(FILE)).asJsonArray.mapNotNull(::Decode);
            if (Older.isEmpty()) return false;
            Shown.add(Old(Component.literal(DIVIDER).withStyle(ChatFormatting.DARK_GRAY)));
            Shown.addAll(Older.take(maxOf(0, CustomChatModule.History.Value - Shown.size)));
            return true;
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not load the chat history", Problem);
            return false;
        }
    }

    private fun Save() {
        if (!Loaded || !Keeps()) return;
        try {
            val Saved: JsonArray = JsonArray();
            Messages.filter {
                Message: GuiMessage -> Message.content().string != DIVIDER;
            }.take(CustomChatModule.History.Value).forEach {
                Message: GuiMessage -> Saved.add(Encode(Message.content()));
            };
            val Draft: Path = FILE.resolveSibling(FILE.fileName.toString() + ".tmp");
            Files.writeString(Draft, Saved.toString());
            Files.move(Draft, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not save the chat history", Problem);
        }
    }

    private fun Operations(): DynamicOps<JsonElement> {
        return Minecraft.getInstance().connection?.registryAccess()?.createSerializationContext(JsonOps.INSTANCE) ?: JsonOps.INSTANCE;
    }

    private fun Encode(Content: Component): JsonElement {
        return ComponentSerialization.CODEC.encodeStart(Operations(), Content).result().orElseGet {
            ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, Component.literal(Content.string)).getOrThrow();
        };
    }

    private fun Decode(Element: JsonElement): GuiMessage? {
        return ComponentSerialization.CODEC.parse(Operations(), Element).result().map(::Old).orElse(null);
    }

    private fun Old(Content: Component): GuiMessage {
        return GuiMessage(Minecraft.getInstance().gui.hud.guiTicks - LONG_AGO, Content, null, GuiMessageSource.SYSTEM_CLIENT, null);
    }

    private fun Aged(Message: GuiMessage): GuiMessage {
        return GuiMessage(Message.addedTime() - LONG_AGO, Message.content(), Message.signature(), Message.source(), Message.tag());
    }
}