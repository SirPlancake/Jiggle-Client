package dev.sirplancake.client.util;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import kotlin.math.roundToInt;

object RenderUtil {
    private const val CAP_HEIGHT: Int = 7;
    private const val SAMPLES: Int = 4;
    private const val HEIGHT_PER_SCALE: Float = 540.0f;
    private const val WIDTH_PER_SCALE: Float = 960.0f;
    private const val ITEM_SIZE: Float = 16.0f;
    private const val ITEM_OPACITY: Float = 0.5f;
    private const val CONTENT_SCALE: Float = 1.2f;
    private val CIRCLES: MutableMap<Int, Identifier> = HashMap();
    private val ICONS: MutableMap<String, Identifier> = HashMap();

    fun TextScale(): Float {
        val Screen: Window = Minecraft.getInstance().window;
        return maxOf(1, minOf((Screen.height / HEIGHT_PER_SCALE).roundToInt(), (Screen.width / WIDTH_PER_SCALE).roundToInt())) * CONTENT_SCALE;
    }

    fun ScalePixels(Value: Int): Int {
        return maxOf(1, (Value * TextScale() / 2.0f).roundToInt());
    }

    fun ToRealPixels(Value: Double): Int {
        return (Value * Minecraft.getInstance().window.guiScale).toInt();
    }

    fun BeginHighResolution(Graphics: GuiGraphicsExtractor) {
        val Scale: Float = 1.0f / Minecraft.getInstance().window.guiScale;
        Graphics.pose().pushMatrix();
        Graphics.pose().scale(Scale, Scale);
    }

    fun EndHighResolution(Graphics: GuiGraphicsExtractor) {
        Graphics.pose().popMatrix();
    }

    fun RoundedBox(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Bottom: Int, Radius: Int, Border: Int, Fill: Int) {
        RoundedFill(Graphics, Left, Top, Right, Bottom, Radius, Border);
        RoundedFill(Graphics, Left + 1, Top + 1, Right - 1, Bottom - 1, maxOf(0, Radius - 1), Fill);
    }

    fun CenteredText(Graphics: GuiGraphicsExtractor, TextFont: Font, Text: String, CenterX: Float, CenterY: Float, Color: Int, Scale: Float = TextScale()) {
        BeginCenteredText(Graphics, TextFont, Text, CenterX, CenterY, Scale);
        Graphics.text(TextFont, Text, 0, 0, Color, false);
        Graphics.pose().popMatrix();
    }

    fun BeginCenteredText(Graphics: GuiGraphicsExtractor, TextFont: Font, Text: String, CenterX: Float, CenterY: Float, Scale: Float) {
        val Left: Float = CenterX - (TextFont.width(Text) - 1) * Scale / 2.0f;
        val Top: Float = CenterY - CAP_HEIGHT * Scale / 2.0f;
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Left.roundToInt().toFloat(), Top.roundToInt().toFloat());
        Graphics.pose().scale(Scale, Scale);
    }

    fun WithAlpha(Color: Int, Opacity: Float): Int {
        val Alpha: Int = ((Color ushr 24) * Opacity.coerceIn(0.0f, 1.0f)).roundToInt();
        return (Alpha shl 24) or (Color and 0xFFFFFF);
    }

    fun RoundedFill(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Right: Int, Bottom: Int, Radius: Int, Color: Int) {
        val Corner: Int = minOf(Radius, (Right - Left) / 2, (Bottom - Top) / 2);
        if (Corner <= 0) {
            Graphics.fill(Left, Top, Right, Bottom, Color);
            return;
        }
        Graphics.fill(Left + Corner, Top, Right - Corner, Bottom, Color);
        Graphics.fill(Left, Top + Corner, Left + Corner, Bottom - Corner, Color);
        Graphics.fill(Right - Corner, Top + Corner, Right, Bottom - Corner, Color);
        val Texture: Identifier = CIRCLES.getOrPut(Corner) {
            CreateCircle(Corner);
        };
        DrawCorner(Graphics, Texture, Left, Top, 0, 0, Corner, Color);
        DrawCorner(Graphics, Texture, Right - Corner, Top, Corner, 0, Corner, Color);
        DrawCorner(Graphics, Texture, Left, Bottom - Corner, 0, Corner, Corner, Color);
        DrawCorner(Graphics, Texture, Right - Corner, Bottom - Corner, Corner, Corner, Corner, Color);
    }

    fun Text(Graphics: GuiGraphicsExtractor, Shown: String, Left: Int, Top: Int, Color: Int, Scale: Float) {
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Left.toFloat(), Top.toFloat());
        Graphics.pose().scale(Scale, Scale);
        Graphics.text(Minecraft.getInstance().font, Shown, 0, 0, Color, false);
        Graphics.pose().popMatrix();
    }

    fun TextWidth(Shown: String, Scale: Float): Int {
        return (Minecraft.getInstance().font.width(Shown) * Scale).roundToInt();
    }

    fun TextHeight(Scale: Float): Int {
        return (CAP_HEIGHT * Scale).roundToInt();
    }

    fun Item(Graphics: GuiGraphicsExtractor, Stack: ItemStack, Left: Int, Top: Int, Size: Int, Opacity: Float) {
        if (Opacity < ITEM_OPACITY) return;
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Left.toFloat(), Top.toFloat());
        Graphics.pose().scale(Size / ITEM_SIZE, Size / ITEM_SIZE);
        Graphics.item(Stack, 0, 0);
        Graphics.pose().popMatrix();
    }

    fun Icon(Graphics: GuiGraphicsExtractor, Name: String, Left: Int, Top: Int, Width: Int, Height: Int, BaseSize: Int, Color: Int) {
        val Scaled: Int = ScalePixels(BaseSize);
        val Size: Int = Scaled + (Height - Scaled) % 2;
        val Texture: Identifier = ICONS.getOrPut(Name) {
            Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "textures/icon/" + Name + ".png");
        };
        Graphics.blit(RenderPipelines.GUI_TEXTURED, Texture, Left + (Width - Size) / 2, Top + (Height - Size) / 2, 0.0f, 0.0f, Size, Size, Size, Size, Color);
    }

    private fun DrawCorner(Graphics: GuiGraphicsExtractor, Texture: Identifier, X: Int, Y: Int, TextureX: Int, TextureY: Int, Corner: Int, Color: Int) {
        Graphics.blit(RenderPipelines.GUI_TEXTURED, Texture, X, Y, TextureX.toFloat(), TextureY.toFloat(), Corner, Corner, Corner * 2, Corner * 2, Color);
    }

    private fun CreateCircle(Radius: Int): Identifier {
        val Image: NativeImage = NativeImage(Radius * 2, Radius * 2, true);
        for (Y: Int in 0 until Radius * 2) {
            for (X: Int in 0 until Radius * 2) Image.setPixel(X, Y, (Coverage(X, Y, Radius) shl 24) or 0xFFFFFF);
        }
        val ID: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "circle/" + Radius);
        Minecraft.getInstance().textureManager.register(ID, DynamicTexture({
            ID.toString();
        }, Image));
        return ID;
    }

    private fun Coverage(PixelX: Int, PixelY: Int, Radius: Int): Int {
        var Covered: Int = 0;
        for (Sample: Int in 0 until SAMPLES * SAMPLES) {
            val X: Float = PixelX + (Sample % SAMPLES + 0.5f) / SAMPLES - Radius;
            val Y: Float = PixelY + (Sample / SAMPLES + 0.5f) / SAMPLES - Radius;
            if (X * X + Y * Y <= Radius * Radius) Covered++;
        }
        return Covered * 255 / (SAMPLES * SAMPLES);
    }
}
