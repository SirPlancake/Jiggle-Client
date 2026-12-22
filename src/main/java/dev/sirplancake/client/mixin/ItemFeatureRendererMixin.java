package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import dev.sirplancake.client.version.FadedTypes;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemFeatureRenderer.class)
public class ItemFeatureRendererMixin {
    @ModifyArg(method = "prepareMainSubmit", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer;getVertexBuilder(Lnet/minecraft/client/renderer/rendertype/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
    private RenderType OnItemType(RenderType Original, @Local(argsOnly = true) ItemFeatureRenderer.Submit Item) {
        return HidePlayersModule.INSTANCE.ItemFaded(Item.tintLayers()) ? FadedTypes.INSTANCE.Item(Original) : Original;
    }

    @ModifyArg(method = "prepareMainSubmit", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/QuadInstance;setColor(I)V"))
    private int OnItemColor(int Color, @Local(argsOnly = true) ItemFeatureRenderer.Submit Item) {
        return HidePlayersModule.INSTANCE.FadeItem(Color, Item.tintLayers());
    }
}