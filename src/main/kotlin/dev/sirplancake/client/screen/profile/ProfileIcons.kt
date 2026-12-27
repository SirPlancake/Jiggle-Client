package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.ItemLook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

object ProfileIcons {
    private val ITEMS: Map<String, Item> = mapOf(
        "FARMING" to Items.GOLDEN_HOE, "MINING" to Items.IRON_PICKAXE, "COMBAT" to Items.IRON_SWORD, "FORAGING" to Items.JUNGLE_SAPLING, "FISHING" to Items.FISHING_ROD,
        "ENCHANTING" to Items.ENCHANTING_TABLE, "ALCHEMY" to Items.BREWING_STAND, "CARPENTRY" to Items.CRAFTING_TABLE, "RUNECRAFTING" to Items.MAGMA_CREAM,
        "SOCIAL" to Items.EMERALD, "TAMING" to Items.WOLF_SPAWN_EGG, "HUNTING" to Items.LEAD, "healer" to Items.GOLDEN_APPLE, "mage" to Items.BLAZE_ROD,
        "berserk" to Items.IRON_AXE, "archer" to Items.BOW, "tank" to Items.LEATHER_CHESTPLATE, "catacombs" to Items.SKELETON_SKULL, "Total" to Items.FILLED_MAP,
        "zombie" to Items.ROTTEN_FLESH, "spider" to Items.COBWEB, "wolf" to Items.BONE, "enderman" to Items.ENDER_PEARL, "blaze" to Items.BLAZE_POWDER, "vampire" to Items.REDSTONE,
        "Networth" to Items.GOLD_INGOT, "Slayers" to Items.DIAMOND_SWORD, "Pets" to Items.BONE, "Purse" to Items.GOLD_NUGGET, "Bank" to Items.GOLD_BLOCK, "Inventory" to Items.CHEST,
        "Essence" to Items.NETHER_STAR, "Ender Chest" to Items.ENDER_CHEST, "Wardrobe" to Items.ARMOR_STAND, "Armor" to Items.DIAMOND_CHESTPLATE, "Equipment" to Items.IRON_CHAIN,
        "Accessories" to Items.TOTEM_OF_UNDYING, "Backpacks" to Items.BUNDLE, "Sacks" to Items.BARREL, "Museum" to Items.ITEM_FRAME, "Personal Vault" to Items.IRON_DOOR,
        "Potion Bag" to Items.POTION, "Fishing Bag" to Items.COD, "Quiver" to Items.ARROW, "Candy Bag" to Items.COOKIE, "Toolkits" to Items.GOLDEN_HOE
    );
    private val BOSSES: List<String> = listOf("The Watcher", "Bonzo", "Scarf", "The Professor", "Thorn", "Livid", "Sadan", "Necron");
    private val STACKS: MutableMap<String, ItemStack> = HashMap();

    fun Of(Name: String): ItemStack {
        return STACKS.getOrPut(Name) {
            ItemStack(ITEMS[Name] ?: Items.PAPER);
        };
    }

    fun Head(ID: String): ItemStack {
        return STACKS.getOrPut(ID) {
            ItemLook.Listed(ID, null);
        };
    }

    fun Pet(Type: String): ItemStack {
        return STACKS.getOrPut("PET_" + Type) {
            ItemLook.Pet(Type, null);
        };
    }

    fun Boss(Floor: String): String {
        return BOSSES[Floor.last().digitToIntOrNull() ?: 0];
    }

    fun Floor(Name: String): ItemStack {
        val Boss: String = Boss(Name);
        if (Boss == BOSSES.first()) return Of("catacombs");
        return Head((if (Name.startsWith('M')) "DIAMOND_" else "GOLD_") + Boss.substringAfterLast(' ').uppercase() + "_HEAD");
    }
}
