package dev.sirplancake.client.version;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.sirplancake.client.module.misc.render.FadingVertices;

class FadingVertexConsumer(Inner: VertexConsumer, Tint: Int) : FadingVertices(Inner, Tint);