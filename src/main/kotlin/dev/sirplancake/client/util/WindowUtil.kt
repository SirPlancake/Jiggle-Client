package dev.sirplancake.client.util;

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
    private val ICON: Identifier = Identifier.withDefaultNamespace("textures/item/cake.png");
    private val ICON_SIZES: IntArray = intArrayOf(16, 32, 48, 64, 128, 256);

    fun Title(): String {
        return JiggleClient.NAME + " | MC-" + SharedConstants.getCurrentVersion().name();
    }

    fun SetIcon(Handle: Long, Vanilla: PackResources): Boolean {
        try {
            val Source: IoSupplier<InputStream> = Vanilla.getResource(PackType.CLIENT_RESOURCES, ICON) ?: return false;
            Source.get().use {
                Stream: InputStream -> NativeImage.read(Stream).use {
                    Image: NativeImage -> Upload(Handle, Image);
                };
            };
            return true;
        } catch (Error: Exception) {
            JiggleClient.LOGGER.error("The window icon could not be set.", Error);
            return false;
        }
    }

    private fun Upload(Handle: Long, Image: NativeImage) {
        val Pixels: IntArray = Image.pixelsABGR;
        val Scaled: List<ByteBuffer> = ICON_SIZES.map {
            Size: Int -> Scale(Pixels, Image.width, Image.height, Size);
        };
        try {
            MemoryStack.stackPush().use {
                Stack: MemoryStack ->
                val Icons: GLFWImage.Buffer = GLFWImage.malloc(ICON_SIZES.size, Stack);
                ICON_SIZES.forEachIndexed {
                    Index: Int, Size: Int -> Icons.position(Index).width(Size).height(Size).pixels(Scaled[Index]);
                };
                GLFW.glfwSetWindowIcon(Handle, Icons.position(0));
            };
        } finally {
            Scaled.forEach {
                Buffer: ByteBuffer -> MemoryUtil.memFree(Buffer);
            };
        }
    }

    private fun Scale(Pixels: IntArray, Width: Int, Height: Int, Size: Int): ByteBuffer {
        val Buffer: ByteBuffer = MemoryUtil.memAlloc(Size * Size * Int.SIZE_BYTES);
        val Target: IntBuffer = Buffer.asIntBuffer();
        for (Y: Int in 0 until Size) {
            for (X: Int in 0 until Size) Target.put(Pixels[Y * Height / Size * Width + X * Width / Size]);
        }
        return Buffer;
    }
}
