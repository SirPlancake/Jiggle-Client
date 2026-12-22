package dev.sirplancake.client.version;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

object WallRenderTypes {
    val LINES: RenderType = Create("wall_lines", RenderPipeline.builder(RenderPipelines.LINES_SNIPPET));
    val QUADS: RenderType = Create("wall_quads", RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET).withCull(false));

    private fun Create(Name: String, Builder: RenderPipeline.Builder): RenderType {
        val Pipeline: RenderPipeline = Builder.withLocation(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "pipeline/" + Name)).withDepthStencilState(DepthStencilState(CompareOp.ALWAYS_PASS, false)).build();
        return RenderType.create("jiggle_" + Name, RenderSetup.builder(Pipeline).setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET).createRenderSetup());
    }
}