package dev.sirplancake.client.module.misc.automation;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

object ExperimentMenu {
    private const val LEFT_BUTTON: Int = 0;
    private const val MIDDLE_BUTTON: Int = 2;
    private const val FILLER: String = "glass_pane";

    fun Screen(): AbstractContainerScreen<*>? {
        return Minecraft.getInstance().gui.screen() as? AbstractContainerScreen<*>;
    }

    fun Title(): String {
        val Open: AbstractContainerScreen<*> = Screen() ?: return "";
        return Strip(Open.title.string);
    }

    fun Slots(): List<Slot> {
        val Open: AbstractContainerScreen<*> = Screen() ?: return listOf();
        val Player: LocalPlayer? = Minecraft.getInstance().player;
        return Open.menu.slots.filter {
            Entry: Slot -> Player == null || Entry.container != Player.inventory;
        };
    }

    fun OwnSlots(): List<Slot> {
        val Open: AbstractContainerScreen<*> = Screen() ?: return listOf();
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return listOf();
        return Open.menu.slots.filter {
            Entry: Slot -> Entry.container == Player.inventory;
        };
    }

    fun SkyBlockID(Stack: ItemStack): String {
        return Stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getStringOr("id", "") ?: "";
    }

    fun StackAt(Index: Int): ItemStack {
        val Slots: List<Slot> = Slots();
        return if (Index in Slots.indices) Slots[Index].item else ItemStack.EMPTY;
    }

    fun ItemID(Stack: ItemStack): String {
        return BuiltInRegistries.ITEM.getKey(Stack.item).path;
    }

    fun Name(Stack: ItemStack): String {
        return if (Stack.isEmpty) "" else Strip(Stack.hoverName.string);
    }

    fun Lore(Stack: ItemStack): List<String> {
        val Lines: ItemLore = Stack.get(DataComponents.LORE) ?: return listOf();
        return Lines.lines().map {
            Line: Component -> Strip(Line.string);
        };
    }

    fun LoreHas(Stack: ItemStack, Text: String): Boolean {
        return Lore(Stack).any {
            Line: String -> Line.contains(Text);
        };
    }

    fun IsFiller(Stack: ItemStack): Boolean {
        return Stack.isEmpty || ItemID(Stack).endsWith(FILLER);
    }

    fun FindName(Text: String): Int {
        return Slots().indexOfFirst {
            Entry: Slot -> Name(Entry.item).contains(Text);
        };
    }

    fun FindLore(Text: String, IgnoreCase: Boolean = false): Int {
        return Slots().indexOfFirst {
            Entry: Slot -> Lore(Entry.item).any {
                Line: String -> Line.contains(Text, IgnoreCase);
            };
        };
    }

    fun Click(Index: Int) {
        val Slots: List<Slot> = Slots();
        if (Index in Slots.indices) Send(Slots[Index], MIDDLE_BUTTON, ContainerInput.CLONE);
    }

    fun LeftClick(Target: Slot) {
        Send(Target, LEFT_BUTTON, ContainerInput.PICKUP);
    }

    private fun Send(Target: Slot, Button: Int, Input: ContainerInput) {
        val Game: Minecraft = Minecraft.getInstance();
        val Open: AbstractContainerScreen<*> = Screen() ?: return;
        val Player: LocalPlayer = Game.player ?: return;
        val Mode: MultiPlayerGameMode = Game.gameMode ?: return;
        Mode.handleContainerInput(Open.menu.containerId, Target.index, Button, Input, Player);
    }

    fun Close() {
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return;
        if (Screen() != null) Player.closeContainer();
    }

    private fun Strip(Text: String): String {
        return ChatFormatting.stripFormatting(Text) ?: "";
    }
}
