package dev.sirplancake.client.util;

class ChatQueue(private val Prefix: String, private val Deliver: (String) -> Unit) {
    private class Message(val Command: String, val Body: String, val MadeAt: Long) {
        var Tries: Int = 0;
    }

    private val Waiting: ArrayDeque<Message> = ArrayDeque();
    private var Pending: Message? = null;
    private var SentAt: Long = 0;
    private var Echoes: Boolean = false;

    fun Add(Command: String, Text: String, Urgent: Boolean, Now: Long) {
        val Added: Message = Message(Command + Prefix + Text, Prefix + Text, Now);
        if (Urgent) Waiting.addFirst(Added) else Waiting.addLast(Added);
    }

    fun Flush(Now: Long) {
        if (Pending != null && Now - SentAt > AnswerTime()) GiveUp();
        Waiting.removeAll {
            Item: Message -> Now - Item.MadeAt > EXPIRE_MILLIS;
        };
        if (Now - SentAt < GAP_MILLIS || (Echoes && Pending != null)) return;
        val Next: Message = Waiting.removeFirstOrNull() ?: return;
        Pending = Next;
        SentAt = Now;
        Next.Tries++;
        Deliver(Next.Command);
    }

    fun Hear(Text: String, Self: String, Now: Long) {
        val Sent: Message = Pending ?: return;
        if (Text.contains(Sent.Body) && Text.substringBefore(Sent.Body).contains(Self)) {
            Echoes = true;
            Pending = null;
            return;
        }
        if (Now - SentAt > AnswerTime()) return;
        if (NO_PARTY in Text) Pending = null;
        if (REJECTIONS.none(Text::contains)) return;
        Pending = null;
        Waiting.addFirst(Sent);
        SentAt = Now;
    }

    private fun GiveUp() {
        val Lost: Message = Pending ?: return;
        Pending = null;
        if (Echoes && Lost.Tries < MAX_TRIES) Waiting.addFirst(Lost);
    }

    private fun AnswerTime(): Long {
        return if (Echoes) ANSWER_MILLIS else GAP_MILLIS;
    }

    companion object {
        private const val GAP_MILLIS: Long = 1200L;
        private const val ANSWER_MILLIS: Long = 3000L;
        private const val EXPIRE_MILLIS: Long = 15000L;
        private const val MAX_TRIES: Int = 3;
        private const val NO_PARTY: String = "You are not in a party";
        private val REJECTIONS: List<String> = listOf("This command is on cooldown!", "Woah slow down, you're doing that too fast!");
    }
}