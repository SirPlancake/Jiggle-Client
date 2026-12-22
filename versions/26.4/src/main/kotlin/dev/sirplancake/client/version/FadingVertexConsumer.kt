package dev.sirplancake.client.version;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sirplancake.client.module.misc.render.FadingVertices;

class FadingVertexConsumer(Inner: VertexConsumer, Tint: Int) : FadingVertices(Inner, Tint) {
    override fun setUv3(U: Float, V: Float): VertexConsumer {
        Inner.setUv3(U, V);
        return this;
    }
}