package dev.sirplancake.client.module.dungeons.misc;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.config.StringSetting;

class SplitRecords {
    companion object {
        private const val PARTS: String = "parts";
        private const val RUN: String = "run";
        private const val UNKNOWN: Long = 0L;
    }

    val Saved: StringSetting = StringSetting("records", "");

    fun BestPart(Floor: String, Index: Int, Count: Int): Long? {
        return Read(Floor, PARTS, Count)?.get(Index)?.takeIf {
            Time: Long -> Time != UNKNOWN;
        };
    }

    fun BestRun(Floor: String, Count: Int): List<Long>? {
        return Read(Floor, RUN, Count);
    }

    fun SavePart(Floor: String, Index: Int, Count: Int, Time: Long) {
        val Times: MutableList<Long> = (Read(Floor, PARTS, Count) ?: List(Count) {
            UNKNOWN;
        }).toMutableList();
        Times[Index] = Time;
        Write(Floor, PARTS, Times);
    }

    fun SaveRun(Floor: String, Times: List<Long>) {
        Write(Floor, RUN, Times);
    }

    private fun Read(Floor: String, Key: String, Count: Int): List<Long>? {
        return Root().getAsJsonObject(Floor)?.getAsJsonArray(Key)?.map(JsonElement::getAsLong)?.takeIf {
            Times: List<Long> -> Times.size == Count;
        };
    }

    private fun Write(Floor: String, Key: String, Times: List<Long>) {
        val All: JsonObject = Root();
        val Entry: JsonObject = All.getAsJsonObject(Floor) ?: JsonObject();
        val List: JsonArray = JsonArray();
        Times.forEach(List::add);
        Entry.add(Key, List);
        All.add(Floor, Entry);
        Saved.Value = All.toString();
    }

    private fun Root(): JsonObject {
        if (Saved.Value.isEmpty()) return JsonObject();
        return try {
            JsonParser.parseString(Saved.Value).asJsonObject;
        } catch (_: RuntimeException) {
            JsonObject();
        };
    }
}
