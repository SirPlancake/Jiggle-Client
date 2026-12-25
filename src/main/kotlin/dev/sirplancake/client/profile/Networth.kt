package dev.sirplancake.client.profile;

import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

class WorthSource(val Member: JsonObject, val ProfileID: String?, val PlayerID: String, val Bank: Double?);

class WorthPart(val Name: String, val Value: Double);

class WorthItem(val Name: String, val Count: Int, val Lore: List<String>, Found: List<WorthPart>, Look: () -> ItemStack) {
    private val Loader: Lazy<ItemStack> = lazy(Look);
    val Parts: List<WorthPart> = Found.filter {
        Part: WorthPart -> Part.Value > 0.0;
    }.sortedByDescending(WorthPart::Value);
    val Each: Double = Parts.sumOf(WorthPart::Value);
    val Value: Double = Each * Count;
    val Icon: ItemStack by Loader;

    fun HasIcon(): Boolean {
        return Loader.isInitialized();
    }

    fun LoadIcon() {
        Loader.value;
    }
}

class WorthCategory(val Name: String, val Value: Double, Found: List<WorthItem>) {
    val Items: List<WorthItem> = Found.sortedByDescending(WorthItem::Value);
}

class Networth(val Categories: List<WorthCategory>, val Notes: List<String>, val Storages: List<Storage>, val Worn: List<WorthItem?>) {
    val Total: Double = Categories.sumOf(WorthCategory::Value);
    val Hidden: Boolean = Categories.isEmpty() && Notes.isNotEmpty();
    private val Ranked: List<Pair<WorthItem, String>> = Categories.flatMap {
        Category: WorthCategory -> Category.Items.map {
            Item: WorthItem -> Item to Category.Name;
        };
    }.sortedByDescending {
        Entry: Pair<WorthItem, String> -> Entry.first.Value;
    };

    fun Top(Limit: Int): List<Pair<WorthItem, String>> {
        return Ranked.take(Limit);
    }
}

class SkyBlockItem(val ID: String, val Name: String, val Count: Int, val Lore: List<String>, val Extra: CompoundTag, val Entry: CompoundTag);
