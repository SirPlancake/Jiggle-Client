package dev.sirplancake.client.module.fishing.misc;

import dev.sirplancake.client.config.BooleanSetting;

class SeaCreature(val Name: String, val Short: String, val Tags: List<String>, val Catch: String, val Option: BooleanSetting) {
    fun Matches(Label: String): Boolean {
        return Tags.any {
            Tag: String -> Label.contains(Tag);
        };
    }

    fun Caught(Text: String): Boolean {
        return Text.contains(Catch, true);
    }
}
