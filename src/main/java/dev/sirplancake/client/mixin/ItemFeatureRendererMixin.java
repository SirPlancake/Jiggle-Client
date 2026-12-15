package dev.sirplancake.client.mixin;

import com.mojang.blaze3d.vertex.QuadInstance;
import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ItemFeatureRenderer.class)
public class ItemFeatureRendererMixin {
    private static final String PREPARE_MAIN = "prepareMainSubmit(Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer$Submit;)V";

    @Redirect(method = PREPARE_MAIN, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/geometry/BakedQuad$MaterialInfo;itemRenderType()Lnet/minecraft/client/renderer/rendertype/RenderType;"))
    private RenderType OnItemType(BakedQuad.MaterialInfo Info, ItemFeatureRenderer.Submit Item) {
        RenderType Original = Info.itemRenderType();
        if (!HidePlayersModule.INSTANCE.ItemFaded(Item.tintLayers())) return Original;
        if (Original == Sheets.cutoutItemSheet()) return Sheets.translucentItemSheet();
        if (Original == Sheets.cutoutBlockItemSheet()) return Sheets.translucentBlockItemSheet();
        return Original;
    }

    @Redirect(method = PREPARE_MAIN, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/QuadInstance;setColor(I)V"))
    private void OnItemColor(QuadInstance Quad, int Color, ItemFeatureRenderer.Submit Item) {
        Quad.setColor(HidePlayersModule.INSTANCE.FadeItem(Color, Item.tintLayers()));
    }
}
