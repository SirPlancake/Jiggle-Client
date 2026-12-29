package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.ChatEvents;
import net.minecraft.network.chat.Component;

object ActionBar {
    private const val FRESH_MILLISECONDS: Long = 5000L;
    private val CODES: Regex = Regex("§.");
    private val HEALTH: Regex = Regex("([\\d,]+)/([\\d,]+)[❤\uE010]");
    private val MANA: Regex = Regex("([\\d,]+)/([\\d,]+)[✎\uE003]");

    private var LastHealth: Stat? = null;
    private var LastMana: Stat? = null;
    private var HeardAt: Long = 0L;

    fun Register() {
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (Overlay) Hear(Message.string);
        };
    }

    fun Hear(Line: String) {
        val Plain: String = Line.replace(CODES, "");
        LastHealth = Find(HEALTH, Plain) ?: return;
        LastMana = Find(MANA, Plain) ?: LastMana;
        HeardAt = System.currentTimeMillis();
    }

    fun Health(): Stat? {
        return if (IsFresh()) LastHealth else null;
    }

    fun Mana(): Stat? {
        return if (IsFresh()) LastMana else null;
    }

    private fun IsFresh(): Boolean {
        return System.currentTimeMillis() - HeardAt < FRESH_MILLISECONDS;
    }

    private fun Find(Pattern: Regex, Line: String): Stat? {
        val Found: MatchResult = Pattern.find(Line) ?: return null;
        val Now: Float = Amount(Found.groupValues[1]) ?: return null;
        val Most: Float = Amount(Found.groupValues[2]) ?: return null;
        return Stat(Found.groupValues[1] + "/" + Found.groupValues[2], if (Most > 0.0f) Now / Most else 0.0f);
    }

    private fun Amount(Digits: String): Float? {
        return Digits.replace(",", "").toFloatOrNull();
    }
}
