package dev.sirplancake.client.version;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

object Textures {
    fun Draw(Graphics: GuiGraphicsExtractor, Texture: Identifier, Left: Int, Top: Int, U: Float, V: Float, Width: Int, Height: Int, TextureWidth: Int, TextureHeight: Int, Color: Int) {
        Graphics.blit(GuiPipeline.TEXTURED, Texture, Left, Top, U, V, Width, Height, TextureWidth, TextureHeight, Color);
    }

    fun Register(ID: Identifier, Image: NativeImage) {
        Minecraft.getInstance().textureManager.registerProvider(ID, ExternalTextureProvider(TextureResources.from2dImage({
            ID.toString();
        }, Image)));
        Image.close();
    }
}