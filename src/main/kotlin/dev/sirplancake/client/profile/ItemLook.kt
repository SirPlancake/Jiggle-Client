package dev.sirplancake.client.profile;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.serialization.Dynamic;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.JsonUtil;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.component.ResolvableProfile;
import java.io.InputStream;
import java.io.Reader;
import java.util.Base64;
import java.util.UUID;

object ItemLook {
    private const val OLD_VERSION: Int = 99;
    private const val DRAGON: String = "DRAGON";
    private const val RUNE: String = "RUNE_";
    private const val RUNE_LEVEL: Int = 2;
    private const val SKULL: String = "SKULL_ITEM";
    private val MATERIALS: Map<String, String> = mapOf(
        "INK_SACK" to "dye", SKULL to "skull", "RAW_FISH" to "fish", "LOG_2" to "log2", "LEAVES_2" to "leaves2", "WOOD" to "planks", "SULPHUR" to "gunpowder", "NETHER_STALK" to "nether_wart",
        "CARROT_ITEM" to "carrot", "POTATO_ITEM" to "potato", "SEEDS" to "wheat_seeds", "MYCEL" to "mycelium", "ENDER_STONE" to "end_stone", "SNOW_BALL" to "snowball", "WATER_LILY" to "waterlily",
        "RAW_BEEF" to "beef", "RAW_CHICKEN" to "chicken", "PORK" to "porkchop", "GRILLED_PORK" to "cooked_porkchop", "EXP_BOTTLE" to "experience_bottle", "WATCH" to "clock", "RED_ROSE" to "red_flower",
        "LONG_GRASS" to "tallgrass", "HARD_CLAY" to "hardened_clay", "STAINED_CLAY" to "stained_hardened_clay", "SMOOTH_BRICK" to "stonebrick", "WORKBENCH" to "crafting_table", "SUGAR_CANE" to "reeds",
        "STORAGE_MINECART" to "chest_minecart", "MUSHROOM_SOUP" to "mushroom_stew", "FIREWORK" to "fireworks", "REDSTONE_COMPARATOR" to "comparator", "DIODE" to "repeater", "CLAY_BRICK" to "brick",
        "BRICK" to "brick_block", "LEASH" to "lead", "QUARTZ_ORE" to "quartz_ore", "EYE_OF_ENDER" to "ender_eye", "ENCHANTMENT_TABLE" to "enchanting_table", "BOOK_AND_QUILL" to "writable_book"
    );

    private val HEADS: Map<String, String> by lazy {
        val File: InputStream = ItemLook::class.java.getResourceAsStream("/assets/" + JiggleClient.MOD_ID + "/head_textures.json") ?: return@lazy mapOf();
        File.reader().use {
            Reader: Reader -> JsonParser.parseReader(Reader).asJsonObject.entrySet().associate {
                Entry: Map.Entry<String, JsonElement> -> Entry.key to Entry.value.asString;
            };
        };
    };

    fun Prepare() {
        Modern(StringTag.valueOf("minecraft:stone"), 0);
    }

    fun Stored(Entry: CompoundTag, Listing: JsonObject?): ItemStack {
        val Data: CompoundTag = Entry.getCompoundOrEmpty("tag");
        val Stack: ItemStack = Updated(Entry.get("id") ?: return ItemStack.EMPTY, Entry.getIntOr("Damage", 0));
        val Texture: CompoundTag? = Data.getCompoundOrEmpty("SkullOwner").getCompoundOrEmpty("Properties").getListOrEmpty("textures").firstOrNull() as? CompoundTag;
        val Extra: CompoundTag = Data.getCompoundOrEmpty("ExtraAttributes");
        if (Texture != null) return Tagged(Head(Texture.getStringOr("Value", "")), Extra);
        val Color: Int = Data.getCompoundOrEmpty("display").getIntOr("color", -1);
        if (Color >= 0) Stack.set(DataComponents.DYED_COLOR, DyedItemColor(Color));
        if (Data.contains("ench")) Stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        Model(Stack, Data.getStringOr("ItemModel", Listing?.let {
            Found: JsonObject -> JsonUtil.Text(Found, "item_model");
        } ?: ""));
        return Tagged(Stack, Extra);
    }

    fun Listed(ID: String, Data: JsonObject?): ItemStack {
        val Extra: CompoundTag = CompoundTag();
        Extra.putString("id", ID);
        val Stack: ItemStack = Known(if (ID.startsWith(RUNE)) ID.dropLast(RUNE_LEVEL) else ID) ?: FromListing(Data);
        return Tagged(Stack, Extra);
    }

    private fun FromListing(Data: JsonObject?): ItemStack {
        if (Data == null) return ItemStack.EMPTY;
        val Texture: String? = JsonUtil.Text(Data, "skin", "value");
        if (Texture != null) return Head(Texture);
        val Material: String = JsonUtil.Text(Data, "material") ?: return ItemStack.EMPTY;
        val Stack: ItemStack = Updated(StringTag.valueOf("minecraft:" + OldName(Material)), JsonUtil.Whole(Data, "durability"));
        if (JsonUtil.Find(Data, "glowing")?.asBoolean == true) Stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        Model(Stack, JsonUtil.Text(Data, "item_model") ?: "");
        return Stack;
    }

    fun Pet(Type: String, Skin: JsonObject?): ItemStack {
        val Skinned: ItemStack = FromListing(Skin);
        if (!Skinned.isEmpty) return Skinned;
        Known(Type)?.let {
            Stack: ItemStack -> return Stack;
        };
        if (Type.endsWith(DRAGON)) return ItemStack(Items.DRAGON_HEAD);
        return Named("minecraft:" + Type.lowercase() + "_spawn_egg");
    }

    private fun Known(Name: String): ItemStack? {
        val Texture: String = HEADS[Name] ?: return null;
        val Skin: String = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + Texture + "\"}}}";
        return Head(Base64.getEncoder().encodeToString(Skin.toByteArray()));
    }

    private fun Tagged(Stack: ItemStack, Extra: CompoundTag): ItemStack {
        if (!Stack.isEmpty) Stack.set(DataComponents.CUSTOM_DATA, CustomData.of(Extra));
        return Stack;
    }

    private fun OldName(Material: String): String {
        return MATERIALS[Material] ?: Material.replace(Regex("^GOLD_(?!INGOT|NUGGET|ORE|BLOCK)"), "GOLDEN_").replace(Regex("^WOOD_(?=SWORD|AXE|PICKAXE|SPADE|HOE)"), "WOODEN_").replace("SPADE", "SHOVEL").lowercase();
    }

    private fun Updated(ID: Tag, Damage: Int): ItemStack {
        return Named(Modern(ID, Damage));
    }

    private fun Modern(ID: Tag, Damage: Int): String {
        val Old: CompoundTag = CompoundTag();
        Old.put("id", ID);
        Old.putByte("Count", 1);
        Old.putShort("Damage", Damage.toShort());
        val Current: Int = SharedConstants.getCurrentVersion().dataVersion().version();
        val Fixed: Tag = DataFixers.getDataFixer().update(References.ITEM_STACK, Dynamic(NbtOps.INSTANCE, Old), OLD_VERSION, Current).value;
        return (Fixed as? CompoundTag)?.getStringOr("id", "") ?: "";
    }

    private fun Named(Name: String): ItemStack {
        val ID: Identifier = Identifier.tryParse(Name) ?: return ItemStack.EMPTY;
        val Found: Item = BuiltInRegistries.ITEM.getOptional(ID).orElse(Items.AIR);
        return ItemStack(Found);
    }

    private fun Head(Texture: String): ItemStack {
        val Textures: PropertyMap = PropertyMap(ImmutableMultimap.of("textures", Property("textures", Texture)));
        val Stack: ItemStack = ItemStack(Items.PLAYER_HEAD);
        Stack.set(DataComponents.PROFILE, ResolvableProfile.createResolved(GameProfile(UUID.nameUUIDFromBytes(Texture.toByteArray()), "", Textures)));
        return Stack;
    }

    private fun Model(Stack: ItemStack, Name: String) {
        if (Stack.isEmpty || Name.isEmpty()) return;
        val ID: Identifier = Identifier.tryParse(Name) ?: return;
        val File: Identifier = Identifier.fromNamespaceAndPath(ID.namespace, "items/" + ID.path + ".json");
        if (Minecraft.getInstance().resourceManager.getResource(File).isPresent) Stack.set(DataComponents.ITEM_MODEL, ID);
    }
}
