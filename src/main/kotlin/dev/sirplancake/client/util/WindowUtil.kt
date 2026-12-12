package dev.sirplancake.client.util;

import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.NativeImage;
import dev.sirplancake.client.JiggleClient;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;

object WindowUtil {
    private class Picture(val Pixels: IntArray, val Width: Int, val Height: Int);

    private val BADGE: Identifier = Identifier.withDefaultNamespace("textures/item/cake.png");
    private val ICON_SIZES: IntArray = intArrayOf(16, 32, 48, 64, 128, 256);
    private const val BADGE_SCALE: Float = 0.5f;

    fun Title(): String {
        return "Minecraft JC " + SharedConstants.getCurrentVersion().name();
    }

    fun SetIcon(Handle: Long, Vanilla: PackResources, Icons: IconSet): Boolean {
        try {
            val Bases: List<Picture> = Icons.getStandardIcons(Vanilla).map {
                Source: IoSupplier<InputStream> -> Load(Source);
            }.sortedBy {
                Base: Picture -> Base.Width;
            };
            val Badge: Picture = Load(Vanilla.getResource(PackType.CLIENT_RESOURCES, BADGE) ?: return false);
            if (Bases.isEmpty()) return false;
            Upload(Handle, Bases, Badge);
            return true;
        } catch (Error: Exception) {
            JiggleClient.LOGGER.error("The window icon could not be set.", Error);
            return false;
        }
    }

    private fun Load(Source: IoSupplier<InputStream>): Picture {
        return Source.get().use {
            Stream: InputStream -> NativeImage.read(Stream).use {
                Image: NativeImage -> Picture(Image.pixelsABGR, Image.width, Image.height);
            };
        };
    }

    private fun Upload(Handle: Long, Bases: List<Picture>, Badge: Picture) {
        val Composed: List<ByteBuffer> = ICON_SIZES.map {
            Size: Int -> Compose(Bases.firstOrNull {
                Base: Picture -> Base.Width >= Size;
            } ?: Bases.last(), Badge, Size);
        };
        try {
            MemoryStack.stackPush().use {
                Stack: MemoryStack ->
                val Icons: GLFWImage.Buffer = GLFWImage.malloc(ICON_SIZES.size, Stack);
                ICON_SIZES.forEachIndexed {
                    Index: Int, Size: Int -> Icons.position(Index).width(Size).height(Size).pixels(Composed[Index]);
                };
                GLFW.glfwSetWindowIcon(Handle, Icons.position(0));
            };
        } finally {
            Composed.forEach {
                Buffer: ByteBuffer -> MemoryUtil.memFree(Buffer);
            };
        }
    }

    private fun Compose(Base: Picture, Badge: Picture, Size: Int): ByteBuffer {
        val BadgeSize: Int = (Size * BADGE_SCALE).toInt();
        val Offset: Int = Size - BadgeSize;
        val Buffer: ByteBuffer = MemoryUtil.memAlloc(Size * Size * Int.SIZE_BYTES);
        val Target: IntBuffer = Buffer.asIntBuffer();
        for (Y: Int in 0 until Size) {
            for (X: Int in 0 until Size) {
                val Under: Int = Sample(Base, X, Y, Size);
                val Inside: Boolean = X >= Offset && Y >= Offset;
                Target.put(if (Inside) Blend(Sample(Badge, X - Offset, Y - Offset, BadgeSize), Under) else Under);
            }
        }
        return Buffer;
    }

    private fun Sample(Image: Picture, X: Int, Y: Int, Size: Int): Int {
        return Image.Pixels[Y * Image.Height / Size * Image.Width + X * Image.Width / Size];
    }

    private fun Blend(Over: Int, Under: Int): Int {
        val OverAlpha: Int = Over ushr 24;
        val UnderAlpha: Int = Under ushr 24;
        val Alpha: Int = OverAlpha + UnderAlpha * (255 - OverAlpha) / 255;
        if (Alpha == 0) return 0;
        var Result: Int = Alpha shl 24;
        for (Shift: Int in intArrayOf(0, 8, 16)) {
            val Top: Int = Over shr Shift and 0xFF;
            val Bottom: Int = Under shr Shift and 0xFF;
            val Channel: Int = (Top * OverAlpha + Bottom * UnderAlpha * (255 - OverAlpha) / 255) / Alpha;
            Result = Result or (Channel shl Shift);
        }
        return Result;
    }
}
