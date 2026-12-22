package dev.sirplancake.client.version;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

object Textures {
    fun Draw(Graphics: GuiGraphicsExtractor, Texture: Identifier, Left: Int, Top: Int, U: Float, V: Float, Width: Int, Height: Int, TextureWidth: Int, TextureHeight: Int, Color: Int) {
        Graphics.blit(RenderPipelines.GUI_TEXTURED, Texture, Left, Top, U, V, Width, Height, TextureWidth, TextureHeight, Color);
    }

    fun Register(ID: Identifier, Image: NativeImage) {
        Minecraft.getInstance().textureManager.register(ID, DynamicTexture({
            ID.toString();
        }, Image));
    }
}