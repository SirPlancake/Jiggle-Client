package dev.sirplancake.client.hud.chat;

enum class ChatChannel(val Label: String, val Hint: String, val Command: String, val Color: Int, private val Pattern: Regex) {
    ALL("All", "Message", "ac ", 0xFFFAFAFA.toInt(), Regex("")),
    PARTY("Party", "Message your party", "pc ", 0xFF60A5FA.toInt(), Regex("^(?:Party|P|Party Finder) > |^[^:]*(?:to join their party|(?:joined|left|disbanded|removed from|to) the party|(?:^|\\s)party (?:was|has been) )")),
    GUILD("Guild", "Message your guild", "gc ", 0xFF4ADE80.toInt(), Regex("^(?:Guild|G|Officer|O) > ")),
    COOP("Co-op", "Message your co-op", "cc ", 0xFF22D3EE.toInt(), Regex("^Co-op > ", RegexOption.IGNORE_CASE)),
    PRIVATE("Private", "Nobody to message yet", "msg ", 0xFFF472B6.toInt(), Regex("^(?:From|To) (?:\\S{0,3} )*(?:\\[[^\\]]+] )?\\w{1,16}\\s?: "));

    fun Matches(Text: String): Boolean {
        return this == ALL || Pattern.containsMatchIn(Text);
    }

    companion object {
        fun Of(Text: String): ChatChannel {
            return entries.firstOrNull {
                Channel: ChatChannel -> Channel != ALL && Channel.Matches(Text);
            } ?: ALL;
        }
    }
}