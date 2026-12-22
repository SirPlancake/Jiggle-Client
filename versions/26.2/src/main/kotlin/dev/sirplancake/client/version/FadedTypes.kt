package dev.sirplancake.client.version;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

object FadedTypes {
    fun Armor(Texture: Identifier): RenderType {
        return RenderTypes.armorTranslucent(Texture);
    }

    fun Item(Original: RenderType): RenderType {
        return when (Original) {
            Sheets.cutoutItemSheet() -> Sheets.translucentItemSheet();
            Sheets.cutoutBlockItemSheet() -> Sheets.translucentBlockItemSheet();
            else -> Original;
        };
    }
}