package dev.sirplancake.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

abstract class Setting<T>(val Key: String, var Value: T) {
    abstract fun Write(): JsonElement;

    abstract fun Read(Element: JsonElement);
}

class BooleanSetting(Key: String, Default: Boolean) : Setting<Boolean>(Key, Default) {
    override fun Write(): JsonElement {
        return JsonPrimitive(Value);
    }

    override fun Read(Element: JsonElement) {
        Value = Element.asString.toBooleanStrict();
    }
}

class IntSetting(Key: String, Default: Int) : Setting<Int>(Key, Default) {
    override fun Write(): JsonElement {
        return JsonPrimitive(Value);
    }

    override fun Read(Element: JsonElement) {
        Value = Element.asInt;
    }
}

class StringSetting(Key: String, Default: String) : Setting<String>(Key, Default) {
    override fun Write(): JsonElement {
        return JsonPrimitive(Value);
    }

    override fun Read(Element: JsonElement) {
        Value = Element.asString;
    }
}
