package dev.sirplancake.client.version;

import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

object FadedTypes {
    fun Armor(Texture: Identifier): RenderType {
        return RenderTypes.entityTranslucent(Texture);
    }

    fun Item(Original: RenderType): RenderType {
        return when (Original) {
            Sheets.cutoutItemSheet() -> Sheets.translucentItemSheet();
            Sheets.cutoutBlockItemSheet() -> Sheets.translucentBlockItemSheet();
            Sheets.cutoutItemGlintSheet() -> Sheets.translucentItemGlintSheet();
            Sheets.cutoutItemGlintSpecialSheet() -> Sheets.translucentItemGlintSpecialSheet();
            Sheets.cutoutBlockItemGlintSheet() -> Sheets.translucentBlockItemGlintSheet();
            Sheets.cutoutBlockItemGlintSpecialSheet() -> Sheets.translucentBlockItemGlintSpecialSheet();
            else -> Original;
        };
    }
}