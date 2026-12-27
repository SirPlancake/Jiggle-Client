package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.NumberUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.ARGB;

class ActivePet(val Name: String, val Level: String, val Color: Int, val Progress: Float? = null, val Experience: String? = null, val Held: String? = null, val HeldColor: Int = ThemeUtil.FOREGROUND) {
    companion object {
        private const val HEADER: String = "Pet:";
        private const val COLUMN: String = "Info";
        private const val MAXED: String = "MAX LEVEL";
        private const val NOTHING: String = "No ";
        private const val FULL: Float = 100.0f;
        private const val CODE: Char = '§';
        private val CODES: Regex = Regex("§.");
        private val PET: Regex = Regex("^\\[Lvl ([\\d,]+)] (?:\\[\\d+] )?(.+)$");
        private val EXPERIENCE: Regex = Regex("^\\+?([\\d,.]+[kM]?)(?:/([\\d,.]+[kM]?))? XP(?: \\(([\\d.]+)%\\))?$");
        private val SWAPPED: Regex = Regex("^(?:Autopet equipped|You summoned) your (\\[Lvl .+?) ?!.*$");
        private val RENAMED: Map<String, String> = mapOf("T-Rex" to "TYRANNOSAURUS", "Iron Golem" to "GOLEM");

        fun IsListed(Tab: List<Component>): Boolean {
            return Tab.any(::IsHeader);
        }

        fun FromTab(Tab: List<Component>): ActivePet? {
            val Section: List<Component> = Tab.dropWhile {
                Line: Component -> !IsHeader(Line);
            }.drop(1).filter {
                Line: Component -> HypixelUtil.Clean(Line.string) != COLUMN;
            }.takeWhile {
                Line: Component -> Line.string.replace(CODES, "").startsWith(' ') && HypixelUtil.Clean(Line.string).isNotEmpty();
            };
            val Texts: List<String> = Section.map {
                Line: Component -> HypixelUtil.Clean(Line.string);
            };
            val Named: Int = Texts.indexOfFirst(PET::matches);
            if (Named < 0) return null;
            val Found: ActivePet = Named(Texts[Named], Section[Named]) ?: return null;
            val Gained: MatchResult? = Texts.firstNotNullOfOrNull(EXPERIENCE::find);
            val Item: Int = Texts.indices.firstOrNull {
                Index: Int -> Index != Named && Texts[Index] != MAXED && !Texts[Index].startsWith(NOTHING) && !EXPERIENCE.matches(Texts[Index]);
            } ?: -1;
            val Next: String = Gained?.groupValues?.get(2) ?: "";
            val Share: Float? = if (Gained == null && MAXED !in Texts) null else if (Next.isEmpty()) 1.0f else (Gained?.groupValues?.get(3)?.toFloatOrNull() ?: 0.0f) / FULL;
            val Amount: String? = Gained?.groupValues?.get(1)?.let(::Shorten);
            return ActivePet(Found.Name, Found.Level, Found.Color, Share, if (Next.isEmpty()) Amount else Amount + " / " + Shorten(Next), Texts.getOrNull(Item), if (Item < 0) ThemeUtil.FOREGROUND else ColorOf(Section[Item], Texts[Item]));
        }

        fun FromChat(Message: Component): ActivePet? {
            val Text: String = SWAPPED.find(HypixelUtil.Clean(Message.string))?.groupValues?.get(1) ?: return null;
            return Named(Text, Message);
        }

        private fun IsHeader(Line: Component): Boolean {
            return HypixelUtil.Clean(Line.string) == HEADER;
        }

        private fun Named(Text: String, Line: Component): ActivePet? {
            val Parts: List<String> = PET.find(Text)?.groupValues ?: return null;
            return ActivePet(Parts[2], Parts[1], ColorOf(Line, Parts[2]));
        }

        private fun ColorOf(Line: Component, Text: String, Above: TextColor? = null): Int {
            val Look: TextColor? = Line.style.color ?: Above;
            val Inner: Component? = Line.siblings.lastOrNull {
                Part: Component -> Part.string.contains(Text);
            };
            if (Inner != null) return ColorOf(Inner, Text, Look);
            val Code: Char? = Line.string.substringBefore(Text).substringAfterLast(CODE, "").firstOrNull();
            val Color: TextColor? = Code?.let(ChatFormatting::getByCode)?.let(TextColor::fromLegacyFormat) ?: Look;
            return ARGB.opaque(Color?.value ?: ThemeUtil.FOREGROUND);
        }

        private fun Shorten(Amount: String): String {
            return Amount.replace(",", "").toDoubleOrNull()?.let(NumberUtil::Short) ?: Amount;
        }
    }

    val Type: String = RENAMED[Name] ?: Name.uppercase().replace(' ', '_').replace('-', '_');
    val Maxed: Boolean = Progress == 1.0f;
}
