package dev.sirplancake.client.version;

import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fc;
import java.util.function.Supplier;

object PlasmaPipelines {
    private val BACKGROUND: GuiPipeline = Lazy(Create("plasma", "plasma"));
    private val TEXT: GuiPipeline = Lazy(Create("plasma_text", "plasma_text"));
    private val GRAYSCALE_TEXT: GuiPipeline = Lazy(Create("plasma_text_grayscale", "plasma_text").withShaderDefine("IS_GRAYSCALE"));

    fun DrawBackground(Graphics: GuiGraphicsExtractor, Texture: Identifier, Time: Float, Width: Int, Height: Int) {
        Graphics.blit(BACKGROUND, Texture, 0, 0, Time, 0.0f, Width, Height, 0, 0, 1, 1, -1);
    }

    fun Glyph(Pose: Matrix3x2fc, Letter: TextRenderable.Styled, Area: ScreenRectangle): GuiElementRenderState {
        return PlasmaGlyph(Pose, Letter, if (Letter.guiPipeline() == GuiPipeline.TEXT_GRAYSCALE) GRAYSCALE_TEXT else TEXT, Area);
    }

    private fun Lazy(Builder: RenderPipeline.Builder): GuiPipeline {
        return GuiPipeline.of(Supplier {
            Builder.build();
        });
    }

    private fun Create(Name: String, ShaderName: String): RenderPipeline.Builder {
        val Shader: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "core/" + ShaderName);
        return RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "pipeline/" + Name))
            .withVertexShader(Shader)
            .withFragmentShader(Shader)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS);
    }
}