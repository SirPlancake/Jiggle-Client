package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.profile.Good;
import dev.sirplancake.client.profile.Market;

class MarketPlace(val Name: String, val Title: String, Key: String, val Goods: (Market) -> List<Good>) {
    companion object {
        const val REMEMBERED: Int = 6;
        private const val BREAK: String = "\n";
    }

    val Searches: BooleanSetting = BooleanSetting(Key, true);
    val Saved: StringSetting = StringSetting(Key + "_searches", "");

    fun Recent(): List<String> {
        return Saved.Value.split(BREAK).filter(String::isNotEmpty);
    }

    fun Remember(Text: String) {
        Saved.Value = (listOf(Text) + Without(Text)).take(REMEMBERED).joinToString(BREAK);
    }

    fun Forget(Text: String) {
        Saved.Value = Without(Text).joinToString(BREAK);
    }

    private fun Without(Text: String): List<String> {
        return Recent().filterNot {
            Known: String -> Known.equals(Text, true);
        };
    }
}