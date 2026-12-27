package dev.sirplancake.client.util;

import java.util.Locale;

object NumberUtil {
    private const val MINUTE: Long = 60L;
    private const val SECOND_MILLIS: Long = 1000L;
    private const val TENTH_MILLIS: Long = 100L;
    private const val WHOLE_LIMIT: Double = 10_000.0;
    private const val THOUSAND: Int = 1000;
    private const val BRIEF_CARRY: Double = 999.5;
    private const val CARRY: Double = 999.995;
    private val UNITS: List<Pair<Double, String>> = listOf(1.0 to "", 1_000.0 to "k", 1_000_000.0 to "M", 1_000_000_000.0 to "B", 1_000_000_000_000.0 to "T");

    fun Short(Value: Double): String {
        if (Value < WHOLE_LIMIT) return Whole(Value);
        val Unit: Pair<Double, String> = UNITS.firstOrNull {
            Option: Pair<Double, String> -> Value / Option.first < CARRY;
        } ?: UNITS.last();
        return Decimal(Value / Unit.first, 2).trimEnd('0').trimEnd('.') + Unit.second;
    }

    fun Brief(Value: Double): String {
        val Unit: Pair<Double, String> = UNITS.firstOrNull {
            Option: Pair<Double, String> -> Value / Option.first < BRIEF_CARRY;
        } ?: UNITS.last();
        val Amount: Double = Value / Unit.first;
        val Places: Int = if (Amount >= 99.95) 0 else if (Amount >= 9.995) 1 else 2;
        return (if (Places == 0) Decimal(Amount, 0) else Decimal(Amount, Places).trimEnd('0').trimEnd('.')) + Unit.second;
    }

    fun Compact(Value: Int): String {
        if (Value < THOUSAND) return Value.toString();
        val Unit: Pair<Double, String> = UNITS.last {
            Option: Pair<Double, String> -> Value >= Option.first;
        };
        return (Value / Unit.first).toInt().toString() + Unit.second;
    }

    fun Whole(Value: Double): String {
        return String.format(Locale.ROOT, "%,d", Value.toLong());
    }

    fun Decimal(Value: Double, Places: Int): String {
        return String.format(Locale.ROOT, "%." + Places + "f", Value);
    }

    fun Stopwatch(Milliseconds: Long): String {
        return Clock(Milliseconds.toDouble()) + "." + Milliseconds % SECOND_MILLIS / TENTH_MILLIS;
    }

    fun Clock(Milliseconds: Double): String {
        val Seconds: Long = Milliseconds.toLong() / SECOND_MILLIS;
        return (Seconds / MINUTE).toString() + ":" + (Seconds % MINUTE).toString().padStart(2, '0');
    }
}
