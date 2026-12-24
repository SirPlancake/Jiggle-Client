package dev.sirplancake.client.profile;

import com.google.gson.JsonObject;
import dev.sirplancake.client.util.JsonUtil;

class StorageReader(private val Pricer: ItemPricer, private val Member: JsonObject) {
    companion object {
        private const val COLUMNS: Int = 9;
        private const val SIDE_COLUMNS: Int = 2;
        private const val SHEET_SLOTS: Int = 45;
        private const val WARDROBE_SLOTS: Int = 36;
        private const val EQUIPPED: String = "equipped_set";
        private val ARMOR: List<String> = listOf("HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS");
        private val EQUIPMENT: List<String> = listOf("EQUIPMENT_SLOT_1", "EQUIPMENT_SLOT_2", "EQUIPMENT_SLOT_3", "EQUIPMENT_SLOT_4");

        fun Sheets(Found: List<WorthItem?>, Size: Int = SHEET_SLOTS): List<StorageSheet> {
            return Found.chunked(Size).mapIndexed {
                Index: Int, Slots: List<WorthItem?> -> StorageSheet((Index + 1).toString(), COLUMNS, Slots);
            };
        }
    }

    private val Armor: List<WorthItem?> = Items("inventory", "inv_armor").reversed();
    private val Equipment: List<WorthItem?> = Items("inventory", "equipment_contents");

    fun Read(): List<Storage> {
        return listOf(
            Storage("Inventory", Inventory()),
            Storage("Wardrobe", Sets("armor", ARMOR, Armor).ifEmpty {
                Sheets(Items("inventory", "wardrobe_contents"), WARDROBE_SLOTS);
            }),
            Storage("Equipment", Sets("equipment", EQUIPMENT, Equipment)),
            Storage("Ender Chest", Sheets(Items("inventory", "ender_chest_contents"))),
            Storage("Backpacks", Backpacks()),
            Storage("Personal Vault", Sheets(Items("inventory", "personal_vault_contents"))),
            Storage("Accessories", Sheets(Items("inventory", "bag_contents", "talisman_bag"))),
            Storage("Potion Bag", Sheets(Items("inventory", "bag_contents", "potion_bag"))),
            Storage("Fishing Bag", Sheets(Items("inventory", "bag_contents", "fishing_bag"))),
            Storage("Quiver", Sheets(Items("inventory", "bag_contents", "quiver"))),
            Storage("Candy Bag", Sheets(Items("shared_inventory", "candy_inventory_contents")))
        ).filter {
            Found: Storage -> Found.Sheets.any {
                Sheet: StorageSheet -> Sheet.Slots.any {
                    Item: WorthItem? -> Item != null;
                };
            };
        };
    }

    private fun Inventory(): List<StorageSheet> {
        val Rows: List<List<WorthItem?>> = Items("inventory", "inv_contents").chunked(COLUMNS);
        if (Rows.isEmpty()) return listOf();
        val Slots: List<WorthItem?> = (Rows.drop(1) + Rows.take(1)).flatMapIndexed {
            Row: Int, Cells: List<WorthItem?> -> listOf(Armor.getOrNull(Row), Equipment.getOrNull(Row)) + Cells;
        };
        return listOf(StorageSheet("1", SIDE_COLUMNS + COLUMNS, Slots, SIDE_COLUMNS));
    }

    private fun Sets(Kind: String, Pieces: List<String>, Worn: List<WorthItem?>): List<StorageSheet> {
        val Stored: JsonObject = JsonUtil.Branch(Member, "loadout", Kind) ?: return listOf();
        val Equipped: Int = JsonUtil.Whole(Stored, EQUIPPED);
        val Found: Map<Int, List<WorthItem?>> = (Stored.keySet().mapNotNull(String::toIntOrNull) + Equipped).associateWith {
            Number: Int -> if (Number == Equipped) Worn else Pieces.map {
                Piece: String -> Items(JsonUtil.Branch(Stored, Number.toString(), Piece)).firstOrNull();
            };
        }.filterValues {
            Set: List<WorthItem?> -> Set.any {
                Item: WorthItem? -> Item != null;
            };
        };
        val Slots: List<WorthItem?> = (1..(Found.keys.maxOrNull() ?: 0)).chunked(COLUMNS).flatMap {
            Numbers: List<Int> -> Pieces.indices.flatMap {
                Row: Int -> (0 until COLUMNS).map {
                    Column: Int -> Found[Numbers.first() + Column]?.getOrNull(Row);
                };
            };
        };
        return Sheets(Slots, WARDROBE_SLOTS);
    }

    private fun Backpacks(): List<StorageSheet> {
        val Filled: JsonObject = JsonUtil.Branch(Member, "inventory", "backpack_contents") ?: return listOf();
        return Filled.keySet().mapNotNull(String::toIntOrNull).sorted().map {
            Slot: Int -> StorageSheet((Slot + 1).toString(), COLUMNS, Items(JsonUtil.Branch(Filled, Slot.toString())));
        };
    }

    private fun Items(vararg Path: String): List<WorthItem?> {
        return Items(JsonUtil.Branch(Member, *Path));
    }

    private fun Items(Holder: JsonObject?): List<WorthItem?> {
        return ItemReader.Slots(Holder).map {
            Found: SkyBlockItem? -> Found?.let(Pricer::Item);
        };
    }
}