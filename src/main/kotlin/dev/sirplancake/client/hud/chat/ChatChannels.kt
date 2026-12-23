package dev.sirplancake.client.hud.chat;

import dev.sirplancake.client.module.misc.render.CustomChatModule;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.HypixelUtil;
import net.minecraft.client.multiplayer.ClientPacketListener;

object ChatChannels {
    private const val NO_RECIPIENT: String = "Nobody has messaged you yet. Right click a message to pick someone.";
    private val SWITCHED: Regex = Regex("^You are now in the (.+) channel!?$");
    private val OPENED: Regex = Regex("^Opened a chat conversation with (?:\\[[^\\]]+] )?(\\w{1,16}) .*");
    private val DIRECT: Regex = Regex("^(From|To) (?:\\S{0,3} )*(?:\\[[^\\]]+] )?(\\w{1,16})\\s?: ");
    private val SPEAKER: Regex = Regex("^(?:(?:(?:Party|P|Guild|G|Officer|O|Co-op) > |From |To |\\[\\d+] )(?:\\S{0,3} )*(?:\\[[^\\]]{1,8}] )?|\\[(?:VIP|MVP|YOUTUBE|ADMIN|GM|MOD)\\+{0,2}] )(\\w{2,16})(?: \\S{0,12})?\\s?: ", RegexOption.IGNORE_CASE);

    var Current: ChatChannel = ChatChannel.ALL
        private set;
    var Recipient: String = ""
        private set;
    private val Unread: MutableSet<ChatChannel> = mutableSetOf();
    private var Server: ChatChannel = ChatChannel.ALL;

    fun Available(): Boolean {
        return CustomChatModule.Enabled && CustomChatModule.Tabs.Value && HypixelUtil.IsHypixel();
    }

    fun Shown(): List<ChatChannel> {
        return if (Available()) ChatChannel.entries else listOf(ChatChannel.ALL);
    }

    fun Active(): ChatChannel {
        return if (Available()) Current else ChatChannel.ALL;
    }

    fun HasUnread(Channel: ChatChannel): Boolean {
        return Channel in Unread;
    }

    fun Select(Channel: ChatChannel) {
        Current = Channel;
        Unread.remove(Channel);
    }

    fun Cycle(Step: Int) {
        val Channels: List<ChatChannel> = ChatChannel.entries;
        Select(Channels[Math.floorMod(Current.ordinal + Step, Channels.size)]);
    }

    fun Message(Name: String) {
        Recipient = Name;
        Select(ChatChannel.PRIVATE);
    }

    fun Prefix(): String {
        return when (Active()) {
            ChatChannel.ALL -> if (Available() && Server != ChatChannel.ALL) ChatChannel.ALL.Command else "";
            ChatChannel.PRIVATE -> ChatChannel.PRIVATE.Command + Recipient + " ";
            else -> Current.Command;
        };
    }

    fun Label(): String {
        return if (Active() == ChatChannel.PRIVATE && Recipient.isNotEmpty()) "To " + Recipient else Active().Label;
    }

    fun Hint(): String {
        return if (Active() == ChatChannel.PRIVATE && Recipient.isNotEmpty()) "Message " + Recipient else Active().Hint;
    }

    @JvmStatic
    fun Deliver(Connection: ClientPacketListener, Message: String): Boolean {
        if (Active() == ChatChannel.PRIVATE && Recipient.isEmpty()) {
            ChatUtil.Send(NO_RECIPIENT);
            return true;
        }
        val Prefix: String = Prefix();
        if (Prefix.isEmpty()) return false;
        Connection.sendCommand(Prefix + Message);
        return true;
    }

    fun Hear(Raw: String) {
        if (!Available()) return;
        val Text: String = HypixelUtil.Clean(Raw);
        SWITCHED.find(Text)?.let {
            Match: MatchResult -> Follow(Match.groupValues[1]);
        };
        OPENED.find(Text)?.let {
            Match: MatchResult ->
            Server = ChatChannel.PRIVATE;
            Message(Match.groupValues[1]);
        };
        DIRECT.find(Text)?.let {
            Match: MatchResult -> if (Recipient.isEmpty() || Match.groupValues[1] == "To" || !ChatInput.HasDraft()) Recipient = Match.groupValues[2];
        };
        val Channel: ChatChannel = ChatChannel.Of(Text);
        if (Channel != ChatChannel.ALL && !(ChatInput.IsOpen() && Current in listOf(ChatChannel.ALL, Channel))) Unread.add(Channel);
    }

    fun Read() {
        if (Active() == ChatChannel.ALL) Unread.clear() else Unread.remove(Current);
    }

    fun Speaker(Raw: String): String? {
        return SPEAKER.find(HypixelUtil.Clean(Raw))?.groupValues?.get(1);
    }

    private fun Follow(Name: String) {
        Server = when {
            Name.contains("PARTY", true) -> ChatChannel.PARTY;
            Name.contains("GUILD", true) || Name.contains("OFFICER", true) -> ChatChannel.GUILD;
            Name.contains("CO-OP", true) -> ChatChannel.COOP;
            else -> ChatChannel.ALL;
        };
        Select(Server);
    }
}