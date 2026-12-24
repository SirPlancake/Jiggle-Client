package dev.sirplancake.client.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import dev.sirplancake.client.JiggleClient;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ByteChannel;
import java.nio.channels.SocketChannel;
import java.util.UUID;

object DiscordLink {
    private const val APPLICATION: String = "1579638020062056554";
    private const val HANDSHAKE: Int = 0;
    private const val FRAME: Int = 1;
    private const val CLOSE: Int = 2;
    private const val PING: Int = 3;
    private const val PONG: Int = 4;
    private const val HEADER_SIZE: Int = 8;
    private const val LARGEST_ANSWER: Int = 1_048_576;
    private const val PIPES: Int = 10;
    private const val CHECK_MILLIS: Long = 1000L;
    private const val UPDATE_MILLIS: Long = 5000L;
    private const val RETRY_MILLIS: Long = 15_000L;
    private const val REPEAT_MILLIS: Long = 60_000L;
    private val VARIABLES: List<String> = listOf("XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP");
    private val FOLDERS: List<String> = listOf("/", "/app/com.discordapp.Discord/", "/snap.discord/");
    private val WINDOWS: Boolean = System.getProperty("os.name").startsWith("Windows");
    private val ADDRESSES: List<String> by lazy(::Addresses);

    @Volatile
    private var Wanted: JsonObject? = null;
    private var Started: Boolean = false;
    private var Link: ByteChannel? = null;
    private var Shown: JsonObject? = null;
    private var ShownAt: Long = 0L;
    private var NextAt: Long = 0L;
    private var Warned: Boolean = false;

    fun Show(Activity: JsonObject?) {
        Wanted = Activity;
        if (Activity == null || Started) return;
        Started = true;
        Thread.ofPlatform().daemon().name("Jiggle Discord Link").start(::Work);
    }

    private fun Work() {
        while (true) {
            val Now: Long = System.currentTimeMillis();
            try {
                Step(Now);
            } catch (_: IOException) {
                Close();
                NextAt = Now + RETRY_MILLIS;
            }
            Thread.sleep(CHECK_MILLIS);
        }
    }

    private fun Step(Now: Long) {
        val Activity: JsonObject = Wanted ?: return Close();
        if (Now < NextAt || Activity == Shown && Now - ShownAt < REPEAT_MILLIS) return;
        val Open: ByteChannel = Link ?: Connect();
        Send(Open, FRAME, Command(Activity).toString());
        Listen(Open);
        Shown = Activity;
        ShownAt = Now;
        NextAt = Now + UPDATE_MILLIS;
    }

    private fun Close() {
        val Open: ByteChannel? = Link;
        Link = null;
        Shown = null;
        runCatching {
            Open?.close();
        };
    }

    private fun Connect(): ByteChannel {
        val Hello: JsonObject = JsonObject();
        Hello.addProperty("v", 1);
        Hello.addProperty("client_id", APPLICATION);
        val Found: ByteChannel = ADDRESSES.firstNotNullOfOrNull(::Open) ?: throw IOException("Discord isn't running.");
        Link = Found;
        Send(Found, HANDSHAKE, Hello.toString());
        Listen(Found);
        return Found;
    }

    private fun Open(Address: String): ByteChannel? {
        return try {
            if (WINDOWS) RandomAccessFile(Address, "rw").channel else SocketChannel.open(UnixDomainSocketAddress.of(Address));
        } catch (_: IOException) {
            null;
        };
    }

    private fun Addresses(): List<String> {
        if (WINDOWS) return List(PIPES) {
            Number: Int -> "\\\\.\\pipe\\discord-ipc-" + Number;
        };
        val Root: String = VARIABLES.firstNotNullOfOrNull(System::getenv) ?: "/tmp";
        return FOLDERS.flatMap {
            Folder: String -> List(PIPES) {
                Number: Int -> Root + Folder + "discord-ipc-" + Number;
            };
        };
    }

    private fun Command(Activity: JsonObject): JsonObject {
        val Arguments: JsonObject = JsonObject();
        Arguments.addProperty("pid", ProcessHandle.current().pid());
        Arguments.add("activity", Activity);
        val Made: JsonObject = JsonObject();
        Made.addProperty("cmd", "SET_ACTIVITY");
        Made.add("args", Arguments);
        Made.addProperty("nonce", UUID.randomUUID().toString());
        return Made;
    }

    private fun Send(Open: ByteChannel, Kind: Int, Text: String) {
        val Body: ByteArray = Text.toByteArray();
        val Packet: ByteBuffer = ByteBuffer.allocate(HEADER_SIZE + Body.size).order(ByteOrder.LITTLE_ENDIAN).putInt(Kind).putInt(Body.size).put(Body).flip();
        while (Packet.hasRemaining()) Open.write(Packet);
    }

    private fun Listen(Open: ByteChannel) {
        while (true) {
            val Header: ByteBuffer = Read(Open, HEADER_SIZE);
            val Kind: Int = Header.getInt();
            val Text: String = String(Read(Open, Header.getInt()).array());
            if (Kind == PING) {
                Send(Open, PONG, Text);
                continue;
            }
            Check(Text);
            if (Kind == CLOSE) throw IOException("Discord closed the connection.");
            return;
        }
    }

    private fun Read(Open: ByteChannel, Size: Int): ByteBuffer {
        if (Size !in 0..LARGEST_ANSWER) throw IOException("Discord sent an unknown answer.");
        val Packet: ByteBuffer = ByteBuffer.allocate(Size).order(ByteOrder.LITTLE_ENDIAN);
        while (Packet.hasRemaining()) if (Open.read(Packet) < 0) throw IOException("Discord closed the connection.");
        return Packet.flip();
    }

    private fun Check(Text: String) {
        val Reason: String = Reason(Text) ?: return;
        if (Warned) return;
        Warned = true;
        JiggleClient.LOGGER.warn("Discord didn't accept the status: {}", Reason);
    }

    private fun Reason(Text: String): String? {
        val Answer: JsonObject = try {
            JsonParser.parseString(Text) as? JsonObject ?: return null;
        } catch (_: JsonParseException) {
            return null;
        };
        return JsonUtil.Text(Answer, "message") ?: JsonUtil.Text(Answer, "data", "message");
    }
}