package dev.sirplancake.client.profile;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.sirplancake.client.util.JsonUtil;

object StoredGear {
    private const val EQUIPPED: String = "equipped_set";
    private const val IN_USE: String = "IN_USE";

    fun Sets(Member: JsonObject): List<SkyBlockItem> {
        val Armor: JsonObject? = JsonUtil.Branch(Member, "loadout", "armor");
        val Stored: List<SkyBlockItem> = if (Armor == null) ItemReader.Contents(JsonUtil.Branch(Member, "inventory", "wardrobe_contents")) else Pieces(Armor);
        val Worn: Set<String> = (ItemReader.Contents(JsonUtil.Branch(Member, "inventory", "inv_armor")) + ItemReader.Contents(JsonUtil.Branch(Member, "inventory", "equipment_contents"))).map(::UniqueID).filter(String::isNotEmpty).toSet();
        return (Stored + Pieces(JsonUtil.Branch(Member, "loadout", "equipment"))).filter {
            Item: SkyBlockItem -> UniqueID(Item) !in Worn;
        };
    }

    fun Tools(Member: JsonObject): List<SkyBlockItem> {
        return listOfNotNull(JsonUtil.Branch(Member, "garden_player_data", "farming_toolkit"), JsonUtil.Branch(Member, "foraging", "hunting_toolkit")).flatMap(::Toolkit);
    }

    private fun Pieces(Sets: JsonObject?): List<SkyBlockItem> {
        if (Sets == null) return listOf();
        val Equipped: String = JsonUtil.Whole(Sets, EQUIPPED).toString();
        return Sets.entrySet().filter {
            Entry: Map.Entry<String, JsonElement> -> Entry.key != Equipped;
        }.flatMap {
            Entry: Map.Entry<String, JsonElement> -> Slots(Entry.value).values;
        }.flatMap {
            Piece: JsonElement -> ItemReader.Contents(Piece as? JsonObject);
        };
    }

    private fun Toolkit(Kit: JsonObject): List<SkyBlockItem> {
        return Kit.entrySet().filter {
            Entry: Map.Entry<String, JsonElement> -> Entry.key != IN_USE;
        }.flatMap {
            Entry: Map.Entry<String, JsonElement> ->
            val Taken: Map<String, JsonElement> = Slots(JsonUtil.Find(Kit, IN_USE, Entry.key));
            Slots(Entry.value).filterKeys {
                Slot: String -> (Taken[Slot] as? JsonPrimitive)?.asBoolean != true;
            }.values;
        }.mapNotNull {
            Tool: JsonElement -> ItemReader.Tool(Tool as? JsonObject);
        };
    }

    private fun Slots(Holder: JsonElement?): Map<String, JsonElement> {
        if (Holder is JsonObject) return Holder.entrySet().associate {
            Entry: Map.Entry<String, JsonElement> -> Entry.key to Entry.value;
        };
        if (Holder !is JsonArray) return mapOf();
        return Holder.withIndex().associate {
            Entry: IndexedValue<JsonElement> -> Entry.index.toString() to Entry.value;
        };
    }

    private fun UniqueID(Item: SkyBlockItem): String {
        return Item.Extra.getStringOr("uuid", "");
    }
}
