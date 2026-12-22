package dev.sirplancake.client.module.dungeons.message;

object LeapMessageModule : MessageModule("leap_message", "Leap Message", "Announces who you leaped to.") {
    private const val START: String = "You have teleported to ";
    private const val END: String = "!";

    override fun Hear(Text: String) {
        if (Text.startsWith(START) && Text.endsWith(END)) Send("Leaped to " + Text.removePrefix(START).removeSuffix(END) + "!");
    }
}
