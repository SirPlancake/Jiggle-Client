package dev.sirplancake.client.profile;

import com.google.gson.JsonObject;
import dev.sirplancake.client.util.JsonUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import java.io.ByteArrayInputStream;
import java.util.Base64;

object ItemReader {
    private const val SIZE_LIMIT: Long = 64L * 1024L * 1024L;

    fun Slots(Holder: JsonObject?): List<SkyBlockItem?> {
        val Encoded: String = JsonUtil.Text(Holder ?: return listOf(), "data") ?: return listOf();
        if (Encoded.isEmpty()) return listOf();
        return Decode(Encoded).getListOrEmpty("i").map {
            Entry: Tag -> (Entry as? CompoundTag)?.let(::Item);
        };
    }

    fun Contents(Holder: JsonObject?): List<SkyBlockItem> {
        return Slots(Holder).filterNotNull();
    }

    fun Tool(Holder: JsonObject?): SkyBlockItem? {
        val Encoded: String = JsonUtil.Text(Holder ?: return null, "data") ?: return null;
        if (Encoded.isEmpty()) return null;
        val Extra: CompoundTag = Decode(Encoded);
        val ID: String = Extra.getStringOr("id", "");
        return if (ID.isEmpty()) null else SkyBlockItem(ID, ID, 1, listOf(), Extra, CompoundTag());
    }

    private fun Decode(Encoded: String): CompoundTag {
        return NbtIo.readCompressed(ByteArrayInputStream(Base64.getDecoder().decode(Encoded)), NbtAccounter.create(SIZE_LIMIT));
    }

    private fun Item(Entry: CompoundTag): SkyBlockItem? {
        val Data: CompoundTag = Entry.getCompoundOrEmpty("tag");
        val Extra: CompoundTag = Data.getCompoundOrEmpty("ExtraAttributes");
        val ID: String = Extra.getStringOr("id", "");
        if (ID.isEmpty()) return null;
        val Display: CompoundTag = Data.getCompoundOrEmpty("display");
        val Name: String = Display.getStringOr("Name", ID);
        val Lore: List<String> = Display.getListOrEmpty("Lore").map {
            Line: Tag -> Line.asString().orElse("");
        };
        return SkyBlockItem(ID, Name, Entry.getIntOr("Count", 1), Lore, Extra, Entry);
    }
}
