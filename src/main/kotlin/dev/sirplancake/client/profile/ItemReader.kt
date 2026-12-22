package dev.sirplancake.client.profile;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import java.io.ByteArrayInputStream;
import java.util.Base64;

object ItemReader {
    private const val SIZE_LIMIT: Long = 64L * 1024L * 1024L;

    fun Read(Encoded: String): List<SkyBlockItem> {
        if (Encoded.isEmpty()) return listOf();
        val Root: CompoundTag = NbtIo.readCompressed(ByteArrayInputStream(Base64.getDecoder().decode(Encoded)), NbtAccounter.create(SIZE_LIMIT));
        return Root.getListOrEmpty("i").mapNotNull {
            Entry: Tag -> (Entry as? CompoundTag)?.let(::Item);
        };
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
