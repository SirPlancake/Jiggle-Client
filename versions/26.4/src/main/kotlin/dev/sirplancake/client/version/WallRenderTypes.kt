package dev.sirplancake.client.version;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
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
        val Pipelines: Map<OitStage?, RenderPipeline> = (listOf<OitStage?>(null) + OitStage.entries).associateWith {
            Stage: OitStage? -> Build(Name, Shape(), Stage);
        };
        return RenderType.create("jiggle_" + Name, RenderSetup.builder {
            Stage: OitStage? -> Pipelines[Stage];
        }.createRenderSetup());
    }

    private fun Build(Name: String, Builder: RenderPipeline.Builder, Stage: OitStage?): RenderPipeline {
        when (Stage) {
            null -> Builder.withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT));
            OitStage.DEPTH_BOUNDS -> Builder.withSnippet(RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET);
            OitStage.TRANSMITTANCE -> Builder.withSnippet(RenderPipelines.OIT_TRANSMITTANCE_SNIPPET);
            OitStage.ACCUMULATE -> Builder.withSnippet(RenderPipelines.OIT_ACCUMULATE_SNIPPET);
        }
        val Suffix: String = if (Stage == null) Name else Name + "_" + Stage.name.lowercase();
        return Builder.withLocation(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "pipeline/" + Suffix)).withDepthStencilState(Optional.empty()).build();
    }
}