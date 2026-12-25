package dev.sirplancake.client.module.misc.render;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

object EnchantLines {
    private const val SEPARATOR: String = ", ";
    private const val COMMA: Char = ',';
    private const val CODE: Char = '§';
    private const val RESET: Char = 'r';
    private const val BLUE: String = "§9";
    private val COLORS: Set<Char> = "0123456789abcdefzABCDEFZ".toSet();
    private val CODES: Regex = Regex("§.");
    private val ENCHANT: Regex = Regex("[A-Za-z][A-Za-z '-]+ (?:[IVXLCDM]+|\\d+)(?: \\d[\\d.,]*[kKmMbB]?)?");

    private class Letter(val Value: Char, val Look: Style, val Codes: String);

    fun Split(Line: Component): List<Component> {
        val Plain: String = Line.string.replace(CODES, "").trim();
        if (!Plain.contains(SEPARATOR) && !Plain.endsWith(COMMA)) return listOf(Line);
        val Names: List<String> = Plain.removeSuffix(COMMA.toString()).split(SEPARATOR);
        if (!Names.all(ENCHANT::matches)) return listOf(Line);
        return Pieces(Read(Line)).map(::Build);
    }

    fun Show(Line: String, Listed: Boolean): List<String> {
        val Enchants: List<String> = Split(Component.literal(Line)).map(Component::getString);
        val Shown: List<String> = Enchants.map(MaxEnchants::Shine);
        if (Listed) return Shown;
        if (Shown == Enchants) return listOf(Line);
        val Ending: String = if (Line.replace(CODES, "").trim().endsWith(COMMA)) "$BLUE$COMMA" else "";
        return listOf(Shown.joinToString(BLUE + SEPARATOR) + Ending);
    }

    private fun Flatten(Line: Component, Parent: Style): List<Component> {
        val Look: Style = Line.style.applyTo(Parent);
        return listOf<Component>(Line.plainCopy().withStyle(Look)) + Line.siblings.flatMap {
            Child: Component -> Flatten(Child, Look);
        };
    }

    private fun Read(Line: Component): List<Letter> {
        val Letters: MutableList<Letter> = mutableListOf();
        Flatten(Line, Style.EMPTY).forEach {
            Piece: Component ->
            val Look: Style = Piece.style;
            val Text: String = Piece.string;
            var Codes: String = "";
            var Index: Int = 0;
            while (Index < Text.length) {
                if (Text[Index] == CODE && Index + 1 < Text.length) {
                    Codes = After(Codes, Text[Index + 1]);
                    Index += 2;
                    continue;
                }
                Letters.add(Letter(Text[Index], Look, Codes));
                Index++;
            }
        };
        return Letters;
    }

    private fun After(Codes: String, Next: Char): String {
        if (Next.lowercaseChar() == RESET) return "";
        return if (Next in COLORS) "$CODE$Next" else "$Codes$CODE$Next";
    }

    private fun Pieces(Letters: List<Letter>): List<List<Letter>> {
        val Found: MutableList<List<Letter>> = mutableListOf();
        var Start: Int = 0;
        for (Index: Int in Letters.indices) {
            if (Letters[Index].Value != COMMA || Letters.getOrNull(Index + 1)?.Value?.isDigit() == true) continue;
            Found.add(Trim(Letters.subList(Start, Index)));
            Start = Index + 1;
        }
        Found.add(Trim(Letters.subList(Start, Letters.size)));
        return Found.filter(List<Letter>::isNotEmpty);
    }

    private fun Trim(Letters: List<Letter>): List<Letter> {
        return Letters.dropWhile {
            Item: Letter -> Item.Value == ' ';
        }.dropLastWhile {
            Item: Letter -> Item.Value == ' ';
        };
    }

    private fun Build(Letters: List<Letter>): Component {
        val Whole: MutableComponent = Component.empty();
        var Index: Int = 0;
        while (Index < Letters.size) {
            val First: Letter = Letters[Index];
            val Run: List<Letter> = Letters.drop(Index).takeWhile {
                Item: Letter -> Item.Look == First.Look && Item.Codes == First.Codes;
            };
            Whole.append(Component.literal(First.Codes + Run.map(Letter::Value).joinToString("")).withStyle(First.Look));
            Index += Run.size;
        }
        return Whole;
    }
}