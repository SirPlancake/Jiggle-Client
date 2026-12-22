package dev.sirplancake.client.version;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import java.util.Optional;

object WallRenderTypes {
    val LINES: RenderType = Create("wall_lines") {
        Transforms()
            .withBindGroupLayout(BindGroupLayouts.FOG)
            .withVertexShader("core/rendertype_lines")
            .withFragmentShader("core/rendertype_lines")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(PrimitiveTopology.LINES);
    };
    val QUADS: RenderType = Create("wall_quads") {
        Transforms()
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS);
    };

    private fun Transforms(): RenderPipeline.Builder {
        return RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withCull(false);
    }

    private fun Create(Name: String, Shape: () -> RenderPipeline.Builder): RenderType {
        val Pipeline: RenderPipeline = Shape()
            .withLocation(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "pipeline/" + Name))
            .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(Optional.empty())
            .build();
        val Layered: OitPipelineSet = OitPipelineSet.builder("jiggle_" + Name, Shape()).withoutDepthTest().build();
        return RenderType.create("jiggle_" + Name, RenderSetup.builder(Pipeline).setOitPipelines(Layered).createRenderSetup());
    }
}