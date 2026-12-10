package dev.sirplancake.client.util;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.mixin.GuiGraphicsExtractorAccessor;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import kotlin.math.roundToInt;

object PlasmaUtil {
    private const val LOOP_NANOS: Long = 60_000_000_000;
    private const val TIME_STEPS: Int = 0xFFFFFF;
    private const val FAINTEST_ALPHA: Int = 4;
    private val UNUSED_TEXTURE: Identifier = Identifier.withDefaultNamespace("textures/item/cake.png");
    private val BACKGROUND: RenderPipeline = Pipeline("plasma", "plasma").build();
    private val TEXT: RenderPipeline = Pipeline("plasma_text", "plasma_text").build();
    private val GRAYSCALE_TEXT: RenderPipeline = Pipeline("plasma_text_grayscale", "plasma_text").withShaderDefine("IS_GRAYSCALE").build();

    fun Draw(Graphics: GuiGraphicsExtractor, Width: Int, Height: Int) {
        Graphics.blit(BACKGROUND, UNUSED_TEXTURE, 0, 0, Time(), 0.0f, Width, Height, 0, 0, 1, 1, -1);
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
                    val Shader: RenderPipeline = if (Glyph.guiPipeline() == RenderPipelines.GUI_TEXT_GRAYSCALE) GRAYSCALE_TEXT else TEXT;
                    State.addGuiElement(PlasmaGlyph(Pose, Glyph, Shader, Area));
                }
            });
        }
        Graphics.pose().popMatrix();
    }

    private fun Time(): Float {
        return Math.floorMod(System.nanoTime(), LOOP_NANOS).toFloat() / LOOP_NANOS;
    }

    private fun Pipeline(Name: String, ShaderName: String): RenderPipeline.Builder {
        val Shader: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "core/" + ShaderName);
        return RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "pipeline/" + Name))
            .withVertexShader(Shader)
            .withFragmentShader(Shader)
            .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS);
    }
}
