package dev.sirplancake.client.util;

import dev.sirplancake.client.mixin.GuiGraphicsExtractorAccessor;
import dev.sirplancake.client.version.PlasmaPipelines;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import kotlin.math.roundToInt;

object PlasmaUtil {
    private const val LOOP_NANOS: Long = 60_000_000_000;
    private const val TIME_STEPS: Int = 0xFFFFFF;
    private const val FAINTEST_ALPHA: Int = 4;
    private val UNUSED_TEXTURE: Identifier = Identifier.withDefaultNamespace("textures/item/cake.png");

    fun Draw(Graphics: GuiGraphicsExtractor, Width: Int, Height: Int) {
        PlasmaPipelines.DrawBackground(Graphics, UNUSED_TEXTURE, Time(), Width, Height);
    }

    fun CenteredText(Graphics: GuiGraphicsExtractor, TextFont: Font, Text: String, CenterX: Float, CenterY: Float, Opacity: Float, Scale: Float) {
        val Alpha: Int = (Opacity.coerceIn(0.0f, 1.0f) * 255).roundToInt();
        if (Alpha < FAINTEST_ALPHA) return;
        val Prepared: Font.PreparedText = TextFont.prepareText(Text, 0.0f, 0.0f, (Alpha shl 24) or (Time() * TIME_STEPS).toInt(), false, 0);
        val State: GuiRenderState = (Graphics as Any as GuiGraphicsExtractorAccessor).State();
        RenderUtil.BeginCenteredText(Graphics, TextFont, Text, CenterX, CenterY, Scale);
        val Pose: Matrix3x2f = Matrix3x2f(Graphics.pose());
        val Area: ScreenRectangle? = Prepared.bounds()?.transformMaxBounds(Pose);
        if (Area != null) {
            Prepared.visit(object : Font.GlyphVisitor {
                override fun acceptGlyph(Glyph: TextRenderable.Styled) {
                    State.addGuiElement(PlasmaPipelines.Glyph(Pose, Glyph, Area));
                }
            });
        }
        Graphics.pose().popMatrix();
    }

    private fun Time(): Float {
        return Math.floorMod(System.nanoTime(), LOOP_NANOS).toFloat() / LOOP_NANOS;
    }
}