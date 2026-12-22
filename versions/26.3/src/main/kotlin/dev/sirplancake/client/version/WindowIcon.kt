package dev.sirplancake.client.version;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.PackResources;
import org.lwjgl.sdl.SDLPixels;
import org.lwjgl.sdl.SDLSurface;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Surface;
import java.nio.ByteBuffer;

object WindowIcon {
    fun Vanilla(): PackResources {
        return Minecraft.getInstance().vanillaPackResources.fullResources();
    }

    fun Set(Handle: Long, Sizes: IntArray, Pictures: List<ByteBuffer>) {
        val Surfaces: List<SDL_Surface> = Sizes.indices.mapNotNull {
            Index: Int -> SDLSurface.SDL_CreateSurfaceFrom(Sizes[Index], Sizes[Index], SDLPixels.SDL_PIXELFORMAT_ABGR8888, Pictures[Index], Sizes[Index] * Int.SIZE_BYTES);
        };
        try {
            val Main: SDL_Surface = Surfaces.firstOrNull() ?: return;
            for (Extra: SDL_Surface in Surfaces.drop(1)) SDLSurface.SDL_AddSurfaceAlternateImage(Main, Extra);
            SDLVideo.SDL_SetWindowIcon(Handle, Main);
        } finally {
            Surfaces.forEach {
                Surface: SDL_Surface -> SDLSurface.SDL_DestroySurface(Surface);
            };
        }
    }
}