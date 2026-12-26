package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.ItemStack;

open class MenuItem(val Slot: Int, val Stack: ItemStack, Rename: (String) -> String = {
    Text: String -> Text;
}) {
    companion object {
        private fun Colored(Line: Component, Around: Style = Style.EMPTY): String {
            val Look: Style = Line.style.applyTo(Around);
            val Own: String = Line.plainCopy().string;
            return (if (Own.isEmpty()) "" else CodeOf(Look) + Own) + Line.siblings.joinToString("") {
                Part: Component -> Colored(Part, Look);
            };
        }

        private fun CodeOf(Look: Style): String {
            val Color: TextColor = Look.color ?: return ChatFormatting.WHITE.toString();
            return (ChatFormatting.entries.firstOrNull {
                Format: ChatFormatting -> TextColor.fromLegacyFormat(Format) == Color;
            } ?: ChatFormatting.WHITE).toString();
        }
    }

    private val Lines: List<Component> = Stack.get(DataComponents.LORE)?.lines() ?: listOf();
    val Name: String = Rename(HypixelUtil.Clean(Stack.hoverName.string));
    val Lore: List<String> = Lines.map {
        Line: Component -> HypixelUtil.Clean(Line.string);
    };
    val Hint: List<String> = (listOf(Stack.hoverName) + Lines).map {
        Line: Component -> Rename(Colored(Line));
    };
}
