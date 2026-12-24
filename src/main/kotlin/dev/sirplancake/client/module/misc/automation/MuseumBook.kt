package dev.sirplancake.client.module.misc.automation;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.JsonUtil;
import java.nio.file.Files;
import java.nio.file.Path;

class MuseumRecipe(val Parts: Map<String, Int>, val Makes: Int);

class MuseumBook(private val Root: Path) {
    companion object {
        private const val CONSTANTS: String = "constants/museum.json";
        private const val CRAFTING: String = "crafting";
        private const val DEFAULT_MAKES: Int = 1;
        private val GRID: List<String> = listOf("A1", "A2", "A3", "B1", "B2", "B3", "C1", "C2", "C3");
        private val FOLDERS: List<String> = listOf("skyblocker/item-repo", "notenoughupdates/repo");
        private val VARIANT: Regex = Regex("-(\\d+)$");
        private val DAMAGE: Regex = Regex(":(\\d+)$");
        private val SET_WORDS: Regex = Regex(" (Armor|Set|Equipment|Outfit|Suit)$");
        private val PLAIN_RARITY: Regex = Regex("(COMMON|UNCOMMON|RARE|EPIC|LEGENDARY|MYTHIC)");
        private val CODES: Regex = Regex("§.");

        fun Find(Config: Path): MuseumBook? {
            val Folder: String = FOLDERS.firstOrNull {
                Entry: String -> Files.isRegularFile(Config.resolve(Entry).resolve(CONSTANTS));
            } ?: return null;
            return MuseumBook(Config.resolve(Folder));
        }
    }

    private val Constants: JsonObject = Read(Root.resolve(CONSTANTS)) ?: JsonObject();
    private val Sets: JsonObject = JsonUtil.Branch(Constants, "sets_to_items") ?: JsonObject();
    private val Special: Set<String> = JsonUtil.Find(Constants, "items", "special")?.asJsonArray?.map(JsonElement::getAsString)?.toSet() ?: setOf();
    private val Loaded: MutableMap<String, JsonObject?> = HashMap();
    val Experience: Map<String, Int> = JsonUtil.Branch(Constants, "itemToXp")?.entrySet()?.associate {
        Entry: Map.Entry<String, JsonElement> -> Entry.key to Entry.value.asInt;
    } ?: mapOf();
    private val Lower: Map<String, String> = JsonUtil.Branch(Constants, "children")?.entrySet()?.associate {
        Entry: Map.Entry<String, JsonElement> -> Entry.key to Entry.value.asString;
    } ?: mapOf();

    private val Variants: Map<String, String> = JsonUtil.Branch(Constants, "mapped_ids")?.entrySet()?.associate {
        Entry: Map.Entry<String, JsonElement> -> Entry.key to Entry.value.asString;
    } ?: mapOf();

    fun Base(ID: String): String {
        return Variants[ID] ?: ID;
    }

    fun Craftable(): List<String> {
        return Experience.keys.filter {
            ID: String -> ID !in Special;
        };
    }

    fun Pieces(ID: String): List<String> {
        return Sets.get(ID)?.asJsonArray?.map(JsonElement::getAsString) ?: listOf(ID);
    }

    fun Chain(ID: String): Set<String> {
        val Found: MutableSet<String> = linkedSetOf();
        var Current: String? = ID;
        while (Current != null && Found.add(Current)) Current = Lower[Current];
        return Found;
    }

    fun Covered(IDs: Collection<String>): Set<String> {
        return IDs.flatMap(::Chain).toSet();
    }

    fun Worth(IDs: Collection<String>): Int {
        return IDs.sumOf {
            ID: String -> Experience[ID] ?: 0;
        };
    }

    fun Name(ID: String): String {
        return if (Sets.has(ID)) JsonUtil.Pretty(ID) + " Set" else ItemName(ID);
    }

    fun ItemName(ID: String): String {
        return JsonUtil.Text(Data(ID) ?: return JsonUtil.Pretty(ID), "displayname")?.replace(CODES, "") ?: JsonUtil.Pretty(ID);
    }

    fun IsMaterial(ID: String): Boolean {
        if (ID in Experience) return false;
        val Lore: List<String> = JsonUtil.Find(Data(ID) ?: return false, "lore")?.asJsonArray?.map(JsonElement::getAsString) ?: return false;
        return PLAIN_RARITY.matches(Lore.lastOrNull()?.replace(CODES, "")?.trim() ?: "");
    }

    fun Entry(Shown: String): String? {
        val Found: List<String> = Experience.keys.filter {
            ID: String -> Matches(ID, Shown);
        };
        return Found.firstOrNull {
            ID: String -> !Sets.has(ID);
        } ?: Found.firstOrNull();
    }

    fun Matches(ID: String, Shown: String): Boolean {
        if (!Sets.has(ID)) return HypixelUtil.Clean(ItemName(ID)) == HypixelUtil.Clean(Shown);
        return JsonUtil.Pretty(ID).replace(SET_WORDS, "").equals(Shown.trim().replace(SET_WORDS, ""), true);
    }

    fun Recipe(ID: String): MuseumRecipe? {
        val Item: JsonObject = Data(ID) ?: return null;
        val Listed: List<JsonObject> = JsonUtil.Find(Item, "recipes")?.asJsonArray?.map(JsonElement::getAsJsonObject) ?: listOf();
        val Shape: JsonObject = JsonUtil.Branch(Item, "recipe") ?: Listed.firstOrNull {
            Entry: JsonObject -> Makes(Entry, ID);
        } ?: return null;
        val Parts: MutableMap<String, Int> = linkedMapOf();
        for (Cell: String in GRID) {
            val Text: String = JsonUtil.Text(Shape, Cell) ?: continue;
            if (Text.isEmpty()) continue;
            val Part: String = Text.substringBeforeLast(':').replace(VARIANT, ":$1");
            Parts.merge(Part, Text.substringAfterLast(':').toDoubleOrNull()?.toInt() ?: 1, Int::plus);
        }
        if (Parts.isEmpty()) return null;
        return MuseumRecipe(Parts, JsonUtil.Whole(Shape, "count").coerceAtLeast(DEFAULT_MAKES));
    }

    private fun Makes(Shape: JsonObject, ID: String): Boolean {
        val Output: String = JsonUtil.Text(Shape, "overrideOutputId") ?: ID;
        return (JsonUtil.Text(Shape, "type") ?: CRAFTING) == CRAFTING && Output == ID;
    }

    private fun Data(ID: String): JsonObject? {
        return Loaded.getOrPut(ID) {
            Read(Root.resolve("items").resolve(ID.replace(DAMAGE, "-$1").replace(':', '-') + ".json"));
        };
    }

    private fun Read(Source: Path): JsonObject? {
        if (!Files.isRegularFile(Source)) return null;
        return JsonParser.parseString(Files.readString(Source)).asJsonObject;
    }
}