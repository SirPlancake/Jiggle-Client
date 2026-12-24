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
    private val BACKGROUND: GuiPipeline = Lazy(Create("plasma", "plasma").withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR));
    private val TEXT: GuiPipeline = Lazy(CreateText("plasma_text"));
    private val GRAYSCALE_TEXT: GuiPipeline = Lazy(CreateText("plasma_text_grayscale").withShaderDefine("IS_GRAYSCALE"));

    fun DrawBackground(Graphics: GuiGraphicsExtractor, Color: Int, Width: Int, Height: Int) {
        Graphics.fill(BACKGROUND, 0, 0, Width, Height, Color);
    }

    fun Glyph(Pose: Matrix3x2fc, Letter: TextRenderable.Styled, Area: ScreenRectangle): GuiElementRenderState {
        return PlasmaGlyph(Pose, Letter, if (Letter.guiPipeline() == GuiPipeline.TEXT_GRAYSCALE) GRAYSCALE_TEXT else TEXT, Area);
    }

    private fun Lazy(Builder: RenderPipeline.Builder): GuiPipeline {
        return GuiPipeline.of(Supplier {
            Builder.build();
        });
    }

    private fun CreateText(Name: String): RenderPipeline.Builder {
        return Create(Name, "plasma_text")
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    private fun Create(Name: String, ShaderName: String): RenderPipeline.Builder {
        val Shader: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "core/" + ShaderName);
        return RenderPipeline.builder()
            .withLocation(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "pipeline/" + Name))
            .withVertexShader(Shader)
            .withFragmentShader(Shader)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withPrimitiveTopology(PrimitiveTopology.QUADS);
    }
}