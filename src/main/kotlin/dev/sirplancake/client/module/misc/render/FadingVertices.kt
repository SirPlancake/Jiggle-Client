package dev.sirplancake.client.module.misc.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.ARGB;

abstract class FadingVertices(protected val Inner: VertexConsumer, private val Tint: Int) : VertexConsumer {
    override fun addVertex(X: Float, Y: Float, Z: Float): VertexConsumer {
        Inner.addVertex(X, Y, Z);
        return this;
    }

    override fun setColor(Red: Int, Green: Int, Blue: Int, Alpha: Int): VertexConsumer {
        Inner.setColor(ARGB.multiply(ARGB.color(Alpha, Red, Green, Blue), Tint));
        return this;
    }

    override fun setColor(Color: Int): VertexConsumer {
        Inner.setColor(ARGB.multiply(Color, Tint));
        return this;
    }

    override fun setUv(U: Float, V: Float): VertexConsumer {
        Inner.setUv(U, V);
        return this;
    }

    override fun setUv1(U: Int, V: Int): VertexConsumer {
        Inner.setUv1(U, V);
        return this;
    }

    override fun setUv2(U: Int, V: Int): VertexConsumer {
        Inner.setUv2(U, V);
        return this;
    }

    override fun setNormal(X: Float, Y: Float, Z: Float): VertexConsumer {
        Inner.setNormal(X, Y, Z);
        return this;
    }

    override fun setLineWidth(Width: Float): VertexConsumer {
        Inner.setLineWidth(Width);
        return this;
    }
}
