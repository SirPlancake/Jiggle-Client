package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

object EnchantListModule : Module {
    private const val ENCHANTS_KEY: String = "enchantments";
    private val LATE: Identifier = Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "enchant_list");

    override val ID: String = "enchant_list";
    override val Name: String = "Enchant List";
    override val Description: String = "Always shows enchants as a list going down, one on each line.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val Weapons: BooleanSetting = BooleanSetting("weapons", false);
    private val Armor: BooleanSetting = BooleanSetting("armor", true);
    private val Equipment: BooleanSetting = BooleanSetting("equipment", true);
    private val Tools: BooleanSetting = BooleanSetting("tools", true);
    private val Others: BooleanSetting = BooleanSetting("others", true);
    override val Stored: List<Setting<*>> = listOf(Weapons, Armor, Equipment, Tools, Others);

    override fun Register() {
        ItemTooltipCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, LATE);
        ItemTooltipCallback.EVENT.register(LATE) {
            Stack: ItemStack, _: Item.TooltipContext, _: TooltipFlag, Lines: MutableList<Component> -> if (Enabled && HasEnchants(Stack) && Wanted(Stack)) Spread(Lines);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Items" to listOf(
            SettingRows.Toggle("Weapons", Weapons),
            SettingRows.Toggle("Armor", Armor),
            SettingRows.Toggle("Equipment", Equipment),
            SettingRows.Toggle("Tools", Tools),
            SettingRows.Toggle("Books And Other", Others)
        ));
    }

    private fun Wanted(Stack: ItemStack): Boolean {
        val Lore: List<Component> = Stack.get(DataComponents.LORE)?.lines() ?: listOf();
        return when (ItemGroup.Of(Lore.map(Component::getString))) {
            ItemGroup.WEAPON -> Weapons.Value;
            ItemGroup.ARMOR -> Armor.Value;
            ItemGroup.EQUIPMENT -> Equipment.Value;
            ItemGroup.TOOL -> Tools.Value;
            ItemGroup.OTHER -> Others.Value;
        };
    }

    private fun HasEnchants(Stack: ItemStack): Boolean {
        return Stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.contains(ENCHANTS_KEY) == true;
    }

    private fun Spread(Lines: MutableList<Component>) {
        val Next: List<Component> = Lines.flatMap(EnchantLines::Split);
        if (Next.size == Lines.size) return;
        Lines.clear();
        Lines.addAll(Next);
    }
}