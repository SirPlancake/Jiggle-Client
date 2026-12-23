package dev.sirplancake.client.hud.chat;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.module.misc.render.CustomChatModule;

object ChatSpam {
    private val RULES: Map<BooleanSetting, Regex> = linkedMapOf(
        CustomChatModule.HideAbilities to Regex("^(?:There are blocks in the way!|This (?:ability|item) is on cooldown|You do not have enough mana|Not enough mana|Used .+! \\([\\d,]+ Mana\\))", RegexOption.IGNORE_CASE),
        CustomChatModule.HideAutopet to Regex("^Autopet (?:equipped your|rule triggered)"),
        CustomChatModule.HideCombos to Regex("^(?:\\+[\\d,]+ Kill Combo|Your Kill Combo has expired!)"),
        CustomChatModule.HideSacks to Regex("^\\[Sacks] [+-]"),
        CustomChatModule.HideStash to Regex("^(?:One or more items didn't fit in your inventory|You have [\\d,]+ (?:items?|materials?) stashed away!|\\(This totals [\\d,]+ types? of materials? stashed!\\)|>>> CLICK HERE to pick (?:them|it) up! <<<)"),
        CustomChatModule.HideLobby to Regex("^(?:(?:>>> )?\\[(?:MVP|VIP)\\+{0,2}] \\w+ (?:slid into|joined) the lobby!|(?:\\S )?FIRE SALE|\\[WATCHDOG ANNOUNCEMENT]|Watchdog has banned|Staff have banned an additional|Blacklisted modifications are a bannable offense!|Sending to server |Warping(?: you to your SkyBlock island| using transfer token)?\\.\\.\\.)")
    );

    fun Active(): List<Boolean> {
        return RULES.keys.map(BooleanSetting::Value);
    }

    fun Hides(Text: String): Boolean {
        return RULES.any {
            Rule: Map.Entry<BooleanSetting, Regex> -> Rule.key.Value && Rule.value.containsMatchIn(Text);
        };
    }
}