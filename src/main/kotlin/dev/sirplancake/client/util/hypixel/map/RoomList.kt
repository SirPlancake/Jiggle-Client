package dev.sirplancake.client.util.hypixel.map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import java.io.BufferedReader;
import java.io.InputStream;

object RoomList {
    private const val FILE: String = "/assets/jiggle-client/dungeon_rooms.json";
    private val ROOMS: Map<Int, RoomInfo> by lazy(::Load);

    fun Find(Core: Int): RoomInfo? {
        return ROOMS[Core];
    }

    private fun Load(): Map<Int, RoomInfo> {
        val Found: MutableMap<Int, RoomInfo> = mutableMapOf();
        try {
            val Source: InputStream = RoomList::class.java.getResourceAsStream(FILE) ?: return Found;
            val Text: String = Source.bufferedReader().use(BufferedReader::readText);
            JsonParser.parseString(Text).asJsonArray.forEach {
                Entry: JsonElement -> Add(Found, Entry.asJsonObject);
            };
        } catch (Problem: Exception) {
            JiggleClient.LOGGER.warn("Could not load the dungeon rooms", Problem);
        }
        return Found;
    }

    private fun Add(Found: MutableMap<Int, RoomInfo>, Entry: JsonObject) {
        val Info: RoomInfo = RoomInfo(Entry.get("name").asString, RoomType.valueOf(Entry.get("type").asString), Entry.get("secrets").asInt);
        Entry.getAsJsonArray("cores").forEach {
            Core: JsonElement -> Found[Core.asInt] = Info;
        };
    }
}
