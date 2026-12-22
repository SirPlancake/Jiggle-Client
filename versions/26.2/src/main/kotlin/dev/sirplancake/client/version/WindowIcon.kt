package dev.sirplancake.client.version;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import java.nio.ByteBuffer;

object WindowIcon {
    fun Vanilla(): PackResources {
        return Minecraft.getInstance().vanillaPackResources;
    }

    fun Set(Handle: Long, Sizes: IntArray, Pictures: List<ByteBuffer>) {
        MemoryStack.stackPush().use {
            Stack: MemoryStack ->
            val Icons: GLFWImage.Buffer = GLFWImage.malloc(Sizes.size, Stack);
            Sizes.forEachIndexed {
                Index: Int, Size: Int -> Icons.position(Index).width(Size).height(Size).pixels(Pictures[Index]);
            };
            GLFW.glfwSetWindowIcon(Handle, Icons.position(0));
        };
    }
}