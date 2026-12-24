package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.Networth;
import dev.sirplancake.client.profile.SkyBlockProfile;
import dev.sirplancake.client.profile.WorthCategory;
import dev.sirplancake.client.profile.WorthItem;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.GAP;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.PADDING;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.SMALL;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

object NetworthPage {
    private const val BANNER_HEIGHT: Int = 104;
    private const val BANNER_LABEL: Int = 22;
    private const val BANNER_TOTAL: Int = 53;
    private const val BANNER_NOTE: Int = 84;
    private const val TOTAL_SIZE: Float = 2.2f;
    private const val COLUMNS: Int = 3;
    private const val CATEGORY_HEIGHT: Int = 62;
    private const val CATEGORY_ICON: Int = 17;
    private const val ICON_SIZE: Int = 28;
    private const val ICON_SPACE: Int = 40;
    private const val CATEGORY_NAME: Int = 20;
    private const val CATEGORY_BAR: Int = 44;
    private const val SLOT_SIZE: Int = 48;
    private const val SLOT_ROWS: Int = 8;
    private const val CATEGORY_LIMIT: Int = 8;
    private const val ESTIMATE: String = "Estimated from current market prices";
    private val COLOR_CODE: Regex = Regex("§[0-69a-e]");

    fun Draw(Painter: ProfilePainter, Profile: SkyBlockProfile): Int {
        val Result: Networth? = Profile.Worth;
        if (Result == null) {
            Banner(Painter, if (Profile.WorthProblem == null) "Loading..." else "Unavailable", Profile.WorthProblem ?: "Adding up every item");
            return BANNER_HEIGHT + GAP;
        }
        if (Result.Hidden) {
            Painter.Hidden(0, 0, Painter.Width, Painter.Height);
            return Painter.Height + GAP;
        }
        Banner(Painter, NumberUtil.Whole(Result.Total), (listOf(ESTIMATE) + Result.Notes).joinToString(" - "));
        val Below: Int = Painter.Grid(Result.Categories, COLUMNS, CATEGORY_HEIGHT, BANNER_HEIGHT + GAP) {
            Category: WorthCategory, X: Int, Y: Int, Width: Int -> DrawCategory(Painter, Category, Result.Total, X, Y, Width);
        };
        if (Result.Top(1).isEmpty()) return Below;
        val Columns: Int = maxOf(1, (Painter.Width + GAP) / (SLOT_SIZE + GAP));
        val Size: Int = (Painter.Width + GAP) / Columns - GAP;
        val Shown: List<Pair<WorthItem, String>> = Result.Top(Columns * SLOT_ROWS);
        val Bottom: Int = Painter.Grid(Shown, Columns, Size, Painter.Heading("Most Valuable Items", Below)) {
            Entry: Pair<WorthItem, String>, X: Int, Y: Int, _: Int -> DrawItem(Painter, Entry.first, Entry.second, X, Y, Size);
        };
        for (Entry: Pair<WorthItem, String> in Shown) Painter.LoadIcon(Entry.first);
        return Bottom;
    }

    private fun Banner(Painter: ProfilePainter, Total: String, Note: String) {
        Painter.Card(0, 0, Painter.Width, BANNER_HEIGHT);
        Centered(Painter, "Networth", BANNER_LABEL, SMALL);
        Painter.Rainbow(Total, (Painter.Width - Painter.TextWidth(Total, TOTAL_SIZE)) / 2, BANNER_TOTAL, TOTAL_SIZE);
        Centered(Painter, Painter.Fit(Note, Painter.Width - PADDING * 2, SMALL), BANNER_NOTE, SMALL);
    }

    private fun Centered(Painter: ProfilePainter, Shown: String, Y: Int, Size: Float) {
        Painter.Text(Shown, (Painter.Width - Painter.TextWidth(Shown, Size)) / 2, Y, ThemeUtil.MUTED_FOREGROUND, Size);
    }

    private fun DrawCategory(Painter: ProfilePainter, Category: WorthCategory, Total: Double, X: Int, Y: Int, Width: Int) {
        val Left: Int = X + PADDING + ICON_SPACE;
        val Right: Int = X + Width - PADDING;
        val Percent: String = NumberUtil.Decimal(Category.Value / Total * 100.0, 1) + "%";
        val PercentWidth: Int = Painter.TextWidth("100.0%", SMALL);
        Painter.Card(X, Y, Width, CATEGORY_HEIGHT);
        Painter.Item(ProfileIcons.Of(Category.Name), X + PADDING, Y + CATEGORY_ICON, ICON_SIZE);
        Painter.Text(Category.Name, Left, Y + CATEGORY_NAME);
        Painter.TextRight(NumberUtil.Short(Category.Value), Right, Y + CATEGORY_NAME);
        Painter.Share(Left, Y + CATEGORY_BAR, Right - Left - PercentWidth - GAP, Category.Value / Total);
        Painter.TextRight(Percent, Right, Y + CATEGORY_BAR, ThemeUtil.MUTED_FOREGROUND, SMALL);
        if (Category.Items.isNotEmpty()) Painter.Explain(X, Y, Width, CATEGORY_HEIGHT) {
            Explain(Category);
        };
    }

    private fun DrawItem(Painter: ProfilePainter, Item: WorthItem, Place: String, X: Int, Y: Int, Size: Int) {
        if (Painter.Sees(Y, Size)) Painter.LoadIcon(Item);
        Painter.Slot(Icon(Item, Place), Item.Count, NameColor(Item.Name), X, Y, Size, {
            WorthModal(Item, Place, Painter.Player);
        }) {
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
        return listOf(Item.Name + Amount) + Item.Lore + listOf("", Row("§7Estimated Value", Item.Value), "§7Stored In: §a" + Place, "", "§eClick to see the breakdown!");
    }

    private fun Explain(Category: WorthCategory): List<String> {
        return listOf("§a" + Category.Name, "") + Limited(Category.Items.map {
            Item: WorthItem -> Item.Name to Item.Value;
        }, CATEGORY_LIMIT) + listOf("", Row("§eTotal", Category.Value));
    }

    private fun Limited(Entries: List<Pair<String, Double>>, Limit: Int): List<String> {
        val Shown: List<String> = Entries.take(Limit).map {
            Entry: Pair<String, Double> -> Row(Entry.first, Entry.second);
        };
        val Rest: List<Pair<String, Double>> = Entries.drop(Limit);
        if (Rest.isEmpty()) return Shown;
        return Shown + Row("§8+" + Rest.size + " more", Rest.sumOf(Pair<String, Double>::second));
    }

    private fun Row(Name: String, Value: Double): String {
        return Name + "§7: §6" + NumberUtil.Short(Value);
    }
}
