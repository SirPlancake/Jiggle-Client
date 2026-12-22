package dev.sirplancake.client.version;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2fc;

class PlasmaGlyph(Pose: Matrix3x2fc, Glyph: TextRenderable, private val Pipeline: RenderPipeline, private val Area: ScreenRectangle) : GuiElementRenderState {
    private val Plain: GlyphRenderState = GlyphRenderState(Pose, Glyph, null);

    override fun buildVertices(Consumer: VertexConsumer) {
        Plain.buildVertices(Consumer);
    }

    override fun pipeline(): RenderPipeline {
        return Pipeline;
    }

    override fun textureSetup(): TextureSetup {
        return Plain.textureSetup();
    }

    override fun scissorArea(): ScreenRectangle? {
        return null;
    }

    override fun bounds(): ScreenRectangle {
        return Area;
    }
}