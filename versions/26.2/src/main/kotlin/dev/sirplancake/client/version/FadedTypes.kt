package dev.sirplancake.client.version;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;

object FadedTypes {
    private const val TEXTURE: String = "Sampler0";
    private val ITEM: RenderType = Create("jiggle_faded_item", TextureAtlas.LOCATION_ITEMS);
    private val BLOCK_ITEM: RenderType = Create("jiggle_faded_block_item", TextureAtlas.LOCATION_BLOCKS);

    fun Armor(Texture: Identifier): RenderType {
        return RenderTypes.armorTranslucent(Texture);
    }

    fun Item(Original: RenderType): RenderType {
        return when (Original) {
            Sheets.cutoutItemSheet() -> ITEM;
            Sheets.cutoutBlockItemSheet() -> BLOCK_ITEM;
            else -> Original;
        };
    }

    private fun Create(Name: String, Atlas: Identifier): RenderType {
        return RenderType.create(Name, RenderSetup.builder(RenderPipelines.ITEM_TRANSLUCENT).withTexture(TEXTURE, Atlas).useLightmap().useOverlay().affectsCrumbling().sortOnUpload().setOutline(RenderSetup.OutlineProperty.AFFECTS_OUTLINE).createRenderSetup());
    }
}