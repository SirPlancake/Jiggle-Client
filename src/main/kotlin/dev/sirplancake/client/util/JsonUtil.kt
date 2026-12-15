package dev.sirplancake.client.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

object JsonUtil {
    fun Find(Root: JsonObject, vararg Path: String): JsonElement? {
        var Current: JsonElement = Root;
        for (Key: String in Path) {
            if (!Current.isJsonObject) return null;
            Current = Current.asJsonObject.get(Key) ?: return null;
        }
        return if (Current.isJsonNull) null else Current;
    }

    fun Branch(Root: JsonObject, vararg Path: String): JsonObject? {
        return Find(Root, *Path) as? JsonObject;
    }

    fun Number(Root: JsonObject, vararg Path: String): Double? {
        val Found: JsonElement = Find(Root, *Path) ?: return null;
        return if (Found.isJsonPrimitive) Found.asDouble else null;
    }

    fun Whole(Root: JsonObject, vararg Path: String): Int {
        return Number(Root, *Path)?.toInt() ?: 0;
    }

    fun Text(Root: JsonObject, vararg Path: String): String? {
        val Found: JsonElement = Find(Root, *Path) ?: return null;
        return if (Found.isJsonPrimitive) Found.asString else null;
    }

    fun Pretty(ID: String): String {
        return ID.lowercase().split('_', ' ').filter(String::isNotEmpty).joinToString(" ") {
            Word: String -> Word.replaceFirstChar(Char::uppercase);
        };
    }
}
