package dev.sirplancake.client.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sirplancake.client.util.JsonUtil;

class PriceTable(Prices: JsonObject, Items: JsonObject) {
    private val Prices: Map<String, Double> = Prices.entrySet().associate {
        Entry: Map.Entry<String, JsonElement> -> Entry.key to Entry.value.asDouble;
    };
    private val Names: MutableMap<String, String> = HashMap();
    private val Listed: MutableMap<String, JsonObject> = HashMap();
    private val Upgrades: MutableMap<String, List<Double>> = HashMap();

    init {
        Items.getAsJsonArray("items").forEach {
            Entry: JsonElement -> AddItem(Entry.asJsonObject);
        };
    }

    fun Has(ID: String): Boolean {
        return ID in Prices;
    }

    fun Of(ID: String): Double {
        return Prices[ID] ?: 0.0;
    }

    fun Priced(): Set<String> {
        return Prices.keys;
    }

    fun Name(ID: String): String {
        return Names[ID] ?: JsonUtil.Pretty(ID);
    }

    fun Named(): Set<String> {
        return Names.keys;
    }

    fun Data(ID: String): JsonObject? {
        return Listed[ID];
    }

    fun StarCosts(ID: String): List<Double> {
        return Upgrades[ID] ?: listOf();
    }

    private fun AddItem(Data: JsonObject) {
        val ID: String = JsonUtil.Text(Data, "id") ?: return;
        Listed[ID] = Data;
        Names[ID] = JsonUtil.Text(Data, "name") ?: return;
        val Costs: JsonElement = JsonUtil.Find(Data, "upgrade_costs") ?: return;
        Upgrades[ID] = Costs.asJsonArray.map {
            Star: JsonElement -> Star.asJsonArray.sumOf {
                Part: JsonElement -> PartCost(Part.asJsonObject);
            };
        };
    }

    private fun PartCost(Part: JsonObject): Double {
        val ID: String = JsonUtil.Text(Part, "item_id") ?: ("ESSENCE_" + JsonUtil.Text(Part, "essence_type"));
        return Of(ID) * (JsonUtil.Number(Part, "amount") ?: 0.0);
    }
}
