package dev.sirplancake.client.hud;

import dev.sirplancake.client.module.misc.render.CustomHotbarModule;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

object HotbarHUD : HotbarPart("custom_hotbar", "Hotbar") {
    private const val LAST: Int = 8;
    private const val LIFT: Int = 4;
    private const val CELL: Int = 20;
    private const val PADDING: Int = 2;
    private const val SPLIT_GAP: Int = 4;
    private const val EDGE: Int = 1;
    private const val ITEM_INSET: Int = 2;
    private const val RADIUS: Int = 4;
    private const val CELL_RADIUS: Int = 3;

    fun Length(): Int {
        return SlotStart(LAST) + CELL + PADDING;
    }

    override fun Editable(): Boolean {
        return CustomHotbarModule.Enabled;
    }

    override fun Visible(): Boolean {
        val Self: LocalPlayer = Minecraft.getInstance().player ?: return false;
        return CustomHotbarModule.Enabled && !Self.isSpectator && !InMenu();
    }

    override fun Bounds(): IntArray {
        return intArrayOf(Scaled(Length()), Scaled(CELL + PADDING * 2));
    }

    override fun HomeLeft(): Int {
        return (Minecraft.getInstance().window.width - Bounds()[0]) / 2;
    }

    override fun HomeTop(): Int {
        return Minecraft.getInstance().window.height - Pixels(LIFT) - Bounds()[1];
    }

    override fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        val Self: LocalPlayer? = Minecraft.getInstance().player;
        val Groups: List<IntRange> = if (CustomHotbarModule.Split.Value) listOf(0 until LAST, LAST..LAST) else listOf(0..LAST);
        for (Group: IntRange in Groups) DrawBox(Graphics, Left + Scaled(SlotStart(Group.first) - PADDING), Top, Left + Scaled(SlotStart(Group.last) + CELL + PADDING), RADIUS);
        for (Index: Int in 0..LAST) {
            val Start: Int = Left + Scaled(SlotStart(Index));
            val Selected: Boolean = Index == Self?.inventory?.selectedSlot;
            DrawSlot(Graphics, Self?.inventory?.getItem(Index) ?: ItemStack.EMPTY, Start, Top + Scaled(PADDING), Selected);
            if (CustomHotbarModule.Numbers.Value) RenderUtil.Text(Graphics, (Index + 1).toString(), Start + Scaled(ITEM_INSET), Top + Scaled(PADDING + ITEM_INSET), if (Selected) ThemeUtil.FOREGROUND else ThemeUtil.MUTED_FOREGROUND, TextScale(), true);
        }
        if (Self != null && !Self.offhandItem.isEmpty) DrawOffhand(Graphics, Self.offhandItem, Left, Top);
    }

    private fun DrawOffhand(Graphics: GuiGraphicsExtractor, Stack: ItemStack, Left: Int, Top: Int) {
        val Width: Int = Scaled(CELL + PADDING * 2);
        val Before: Int = Left - Scaled(SPLIT_GAP) - Width;
        val Start: Int = if (Before >= 0) Before else Left + Bounds()[0] + Scaled(SPLIT_GAP);
        DrawBox(Graphics, Start, Top, Start + Width, RADIUS);
        DrawSlot(Graphics, Stack, Start + Scaled(PADDING), Top + Scaled(PADDING), false);
    }

    private fun DrawSlot(Graphics: GuiGraphicsExtractor, Stack: ItemStack, Left: Int, Top: Int, Selected: Boolean) {
        val Side: Int = Scaled(CELL);
        val Edge: Int = Scaled(EDGE);
        RenderUtil.RoundedFill(Graphics, Left, Top, Left + Side, Top + Side, Scaled(CELL_RADIUS), if (Selected) ThemeUtil.RING else ThemeUtil.SURFACE);
        if (Selected) RenderUtil.RoundedFill(Graphics, Left + Edge, Top + Edge, Left + Side - Edge, Top + Side - Edge, Scaled(CELL_RADIUS - EDGE), ThemeUtil.HOVER_SURFACE);
        if (Stack.isEmpty) return;
        val Inset: Int = Scaled(ITEM_INSET);
        val Nudge: Int = if (Stack.`is`(Items.NETHER_STAR)) Edge / 2 else 0;
        RenderUtil.Item(Graphics, Stack, Left + Inset - Nudge, Top + Inset - Nudge, Side - Inset * 2, 1.0f, true);
    }

    private fun SlotStart(Index: Int): Int {
        val Apart: Int = if (Index == LAST && CustomHotbarModule.Split.Value) PADDING * 2 + SPLIT_GAP - GAP else 0;
        return PADDING + Index * (CELL + GAP) + Apart;
    }
}
