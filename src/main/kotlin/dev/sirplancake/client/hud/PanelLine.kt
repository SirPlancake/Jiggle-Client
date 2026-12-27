package dev.sirplancake.client.hud;

import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.world.item.ItemStack;

class PanelLine(
    val Label: String,
    val Value: String = "",
    val Color: Int = ThemeUtil.FOREGROUND,
    val ValueColor: Int = ThemeUtil.FOREGROUND,
    val Extra: String? = null,
    val ExtraColor: Int = ThemeUtil.FOREGROUND,
    val Bar: Float? = null,
    val BarColor: Int = ThemeUtil.FOREGROUND,
    val Icon: ItemStack? = null,
    val Marked: Boolean = false,
    val Ruled: Boolean = false
);
