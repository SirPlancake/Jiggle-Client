package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.module.misc.render.EnchantLines;
import dev.sirplancake.client.module.misc.render.EnchantListModule;
import dev.sirplancake.client.profile.WorthItem;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

object WorthSlot {
    private val COLOR_CODE: Regex = Regex("§[0-69a-e]");

    fun Draw(Painter: ProfilePainter, Item: WorthItem, Place: String, X: Int, Y: Int, Size: Int) {
        if (Painter.Sees(Y, Size)) Painter.LoadIcon(Item);
        val Open: (() -> WorthModal)? = if (Item.Value <= 0.0) null else ({
            WorthModal(Item, Place, Painter.Player);
        });
        Painter.Slot(Icon(Item, Place), Item.Count, NameColor(Item.Name), X, Y, Size, Open) {
            Explain(Item, Place);
        };
    }

    private fun Icon(Item: WorthItem, Place: String): ItemStack {
        if (!Item.HasIcon()) return ItemStack.EMPTY;
        return if (Item.Icon.isEmpty) ProfileIcons.Of(Place) else Item.Icon;
    }

    private fun NameColor(Name: String): Int {
        val Code: Char = COLOR_CODE.find(Name)?.value?.last() ?: return ThemeUtil.MUTED_FOREGROUND;
        return ARGB.opaque(TextColor.fromLegacyFormat(ChatFormatting.getByCode(Code) ?: return ThemeUtil.MUTED_FOREGROUND)?.value ?: return ThemeUtil.MUTED_FOREGROUND);
    }

    private fun Explain(Item: WorthItem, Place: String): List<String> {
        val Amount: String = if (Item.Count > 1) " §8x" + NumberUtil.Whole(Item.Count.toDouble()) else "";
        val Listed: Boolean = EnchantListModule.Lists(Item.Icon, Item.Lore);
        val Named: List<String> = listOf(Item.Name + Amount) + Item.Lore.flatMap {
            Line: String -> EnchantLines.Show(Line, Listed);
        };
        if (Item.Value <= 0.0) return Named;
        return Named + listOf("", "§7Estimated Value: §6" + NumberUtil.Short(Item.Value), "§7Stored In: §a" + Place, "", "§eClick to see the breakdown!");
    }
}