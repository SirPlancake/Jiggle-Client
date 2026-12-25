package dev.sirplancake.client.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sirplancake.client.util.JsonUtil;

class NetworthCalculator(val Prices: PriceTable) {
    companion object {
        private val LISTED: Set<String> = setOf("Sacks", "Toolkits");
        private val STORAGES: List<Pair<String, List<String>>> = listOf(
            "Armor" to listOf("inventory", "inv_armor"),
            "Equipment" to listOf("inventory", "equipment_contents"),
            "Inventory" to listOf("inventory", "inv_contents"),
            "Ender Chest" to listOf("inventory", "ender_chest_contents"),
            "Accessories" to listOf("inventory", "bag_contents", "talisman_bag"),
            "Personal Vault" to listOf("inventory", "personal_vault_contents"),
            "Fishing Bag" to listOf("inventory", "bag_contents", "fishing_bag"),
            "Quiver" to listOf("inventory", "bag_contents", "quiver")
        );

        fun Carried(Member: JsonObject): List<SkyBlockItem> {
            return Stored(Member).flatMap(Pair<String, List<SkyBlockItem>>::second) + Backpacks(Member);
        }

        private fun Stored(Member: JsonObject): List<Pair<String, List<SkyBlockItem>>> {
            return STORAGES.map {
                (Name: String, Path: List<String>) -> Name to ItemReader.Contents(JsonUtil.Branch(Member, *Path.toTypedArray()));
            } + listOf("Wardrobe" to StoredGear.Sets(Member), "Toolkits" to StoredGear.Tools(Member));
        }

        private fun Backpacks(Member: JsonObject): List<SkyBlockItem> {
            val Icons: JsonObject = JsonUtil.Branch(Member, "inventory", "backpack_icons") ?: JsonObject();
            val Filled: JsonObject = JsonUtil.Branch(Member, "inventory", "backpack_contents") ?: JsonObject();
            return (Icons.entrySet() + Filled.entrySet()).flatMap {
                Entry: Map.Entry<String, JsonElement> -> ItemReader.Contents(Entry.value as? JsonObject);
            };
        }
    }

    private val Pricer: ItemPricer = ItemPricer(Prices);

    fun Calculate(Source: WorthSource, Museum: JsonObject?): Networth {
        val Member: JsonObject = Source.Member;
        val Stored: List<WorthCategory> = Stored(Member).map {
            (Name: String, Items: List<SkyBlockItem>) -> Priced(Name, Items);
        };
        val Categories: List<WorthCategory> = listOf(
            WorthCategory("Purse", JsonUtil.Number(Member, "currencies", "coin_purse") ?: 0.0, listOf()),
            WorthCategory("Bank", Source.Bank ?: 0.0, listOf()),
            Priced("Backpacks", Backpacks(Member)),
            Pets(Member),
            Sacks(Member),
            Essence(Member),
            Priced("Museum", Donated(Museum))
        ) + Stored;
        val Reader: StorageReader = StorageReader(Pricer, Member);
        val Storages: List<Storage> = Reader.Read() + Categories.filter {
            Category: WorthCategory -> Category.Name in LISTED && Category.Items.isNotEmpty();
        }.map {
            Category: WorthCategory -> Storage(Category.Name, StorageReader.Sheets(Category.Items));
        };
        return Networth(Categories.filter {
            Category: WorthCategory -> Category.Value > 0.0;
        }.sortedByDescending(WorthCategory::Value), Notes(Source, Museum), Storages, Reader.Armor);
    }

    private fun Notes(Source: WorthSource, Museum: JsonObject?): List<String> {
        return listOfNotNull(
            if (JsonUtil.Find(Source.Member, "inventory", "inv_contents") == null) "Inventory is hidden" else null,
            if (Source.Bank == null) "Bank is hidden" else null,
            if (Museum == null) "Museum isn't available" else null
        );
    }

    private fun Priced(Name: String, Items: List<SkyBlockItem>): WorthCategory {
        return Category(Name, Items.map(Pricer::Item));
    }

    private fun Category(Name: String, Items: List<WorthItem>): WorthCategory {
        return WorthCategory(Name, Items.sumOf(WorthItem::Value), Items.filter {
            Item: WorthItem -> Item.Value > 0.0;
        });
    }

    private fun Pets(Member: JsonObject): WorthCategory {
        val Listed: JsonElement? = JsonUtil.Find(Member, "pets_data", "pets");
        return Category("Pets", Listed?.asJsonArray?.map {
            Entry: JsonElement -> Pricer.Pet(Entry.asJsonObject);
        } ?: listOf());
    }

    private fun Sacks(Member: JsonObject): WorthCategory {
        val Counts: JsonObject = JsonUtil.Branch(Member, "inventory", "sacks_counts") ?: JsonObject();
        return Category("Sacks", Counts.entrySet().map {
            Entry: Map.Entry<String, JsonElement> -> Pricer.Plain(Prices.Name(Entry.key), Entry.key, Entry.value.asInt);
        });
    }

    private fun Essence(Member: JsonObject): WorthCategory {
        val Types: JsonObject = JsonUtil.Branch(Member, "currencies", "essence") ?: JsonObject();
        return Category("Essence", Types.keySet().map {
            Type: String ->
            val Amount: Double = JsonUtil.Number(Types, Type, "current") ?: 0.0;
            Pricer.Plain(JsonUtil.Pretty(Type) + " Essence", "ESSENCE_" + Type, Amount.toInt());
        });
    }

    private fun Donated(Museum: JsonObject?): List<SkyBlockItem> {
        if (Museum == null) return listOf();
        val Regular: List<JsonElement> = JsonUtil.Branch(Museum, "items")?.entrySet()?.map(Map.Entry<String, JsonElement>::value) ?: listOf();
        val Special: List<JsonElement> = JsonUtil.Find(Museum, "special")?.asJsonArray?.toList() ?: listOf();
        return (Regular + Special).mapNotNull {
            Entry: JsonElement -> Entry as? JsonObject;
        }.filter {
            Entry: JsonObject -> JsonUtil.Find(Entry, "borrowing")?.asBoolean != true;
        }.flatMap {
            Entry: JsonObject -> ItemReader.Contents(JsonUtil.Branch(Entry, "items"));
        };
    }
}
