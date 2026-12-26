package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.module.misc.other.MarketDraft;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.hypixel.MenuEdit;
import dev.sirplancake.client.util.hypixel.MenuStep;
import net.minecraft.client.input.KeyEvent;
import kotlin.math.round;

class MarketForm(var Draft: MarketDraft, Durations: List<String>, private val OnEdit: (MenuEdit) -> Unit, OnSwitch: () -> Unit) {
    companion object {
        private const val BIN: String = "BIN";
        private const val AUCTION: String = "Auction";
        private const val DURATION: String = "Duration";
        private const val OTHER: String = "Other...";
        private const val PRICE_LENGTH: Int = 15;
        private const val HIGHEST: Double = 999_999_999_999.0;
        private val PRICE: Regex = Regex("(\\d[\\d,]*(?:\\.\\d+)?) ?([kmb]?)");
        private val UNITS: Map<String, Double> = mapOf("" to 1.0, "k" to 1_000.0, "m" to 1_000_000.0, "b" to 1_000_000_000.0);
    }

    val Type: SelectWidget = SelectWidget(listOf(BIN, AUCTION), setOf(if (Draft.IsBIN) BIN else AUCTION)) {
        Picked: Set<String> -> if ((BIN in Picked) != Draft.IsBIN) OnSwitch();
    };
    val Duration: SelectWidget = SelectWidget((Durations + Draft.Lasts).distinct() + OTHER, setOf(Draft.Lasts)) {
        Picked: Set<String> -> PickDuration(Picked.single());
    };
    val Price: InputWidget = InputWidget(Draft.PriceText, PRICE_LENGTH, {
        Letter: Char -> Letter.isDigit() || Letter.lowercaseChar() in ",.kmb";
    }, {
        _: String ->
    });

    var Misread: Boolean = false
        private set;

    fun Resume(Old: MarketForm) {
        if (!Old.Price.Focused) return;
        Old.Price.Focused = false;
        Price.SetText(Old.Price.Text());
        Price.Focused = true;
    }

    fun Shows(Next: MarketDraft): Boolean {
        return Next.IsBIN == Draft.IsBIN && Next.PriceText == Draft.PriceText && Next.Lasts == Draft.Lasts;
    }

    fun PressPrice(MouseX: Int, MouseY: Int): Boolean {
        if (Price.IsOver(MouseX, MouseY)) {
            val Fresh: Boolean = !Price.Focused;
            Price.Focused = true;
            Price.MouseClicked(MouseX, MouseY);
            if (Fresh) Price.SelectAll();
            Misread = false;
            return true;
        }
        if (!Price.Focused) return false;
        Price.Focused = false;
        return Commit();
    }

    fun KeyPressed(Event: KeyEvent): Boolean {
        if (!Price.Focused) return false;
        if (Event.key() == InputConstants.KEY_ESCAPE) Price.SetText(Draft.PriceText);
        Price.KeyPressed(Event.key(), Event.modifiers());
        if (!Price.Focused) Commit();
        return true;
    }

    private fun Commit(): Boolean {
        val Wanted: Double? = Worth(Price.Text());
        Misread = Wanted == null || Wanted < 1.0 || Wanted > HIGHEST;
        if (Wanted == null || Misread || Wanted == Worth(Draft.PriceText)) {
            Price.SetText(Draft.PriceText);
            return false;
        }
        Price.SetText(NumberUtil.Whole(Wanted));
        OnEdit(MenuEdit(Draft.PriceName, listOf(MenuStep.Press(Draft.PriceName), MenuStep.Sign(Wanted.toLong().toString()))));
        return true;
    }

    private fun Worth(Text: String): Double? {
        val Found: MatchResult = PRICE.matchEntire(Text.trim().lowercase()) ?: return null;
        val Amount: Double = Found.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null;
        return round(Amount * UNITS.getValue(Found.groupValues[2]));
    }

    private fun PickDuration(Name: String) {
        if (Name == Draft.Lasts) return;
        val Open: MenuStep = MenuStep.Press(DURATION);
        OnEdit(if (Name == OTHER) MenuEdit(DURATION, listOf(Open), Leaves = true) else MenuEdit(DURATION, listOf(Open, MenuStep.Press(Name))));
    }
}
