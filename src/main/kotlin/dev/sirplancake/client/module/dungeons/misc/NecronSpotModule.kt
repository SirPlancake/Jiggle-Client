package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import java.lang.ref.WeakReference;

object NecronSpotModule : Module {
    private const val CORE_OPENED: String = "The Core entrance is opening!";
    private const val NECRON: String = "[BOSS] Necron:";
    private const val WITHER_KING: String = "[BOSS] Wither King:";
    private val SPOTS: List<BlockPos> = BlockPos.betweenClosed(53, 63, 113, 55, 63, 115).map(BlockPos::immutable);
    private val CODES: Regex = Regex("§.");

    override val ID: String = "necron_spot";
    override val Name: String = "Necron Spot";
    override val Description: String = "Highlights the blocks left in the 3x3 at 54 63 114, from the moment Goldor's core opens.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.0.4";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    private val SpotColor: IntSetting = IntSetting("color", 0x55A855F7);
    override val Stored: List<Setting<*>> = listOf(ThroughWalls, SpotColor);

    private var FightLevel: WeakReference<ClientLevel?> = WeakReference(null);

    override fun Register() {
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to listOf(
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger(),
            SettingRows.Color("Color", SpotColor)
        ));
    }

    private fun Hear(Text: String) {
        if (Text == CORE_OPENED || Text.startsWith(NECRON)) FightLevel = WeakReference(Minecraft.getInstance().level);
        if (Text.startsWith(WITHER_KING)) FightLevel.clear();
    }

    private fun Render(Context: WorldContext) {
        val Fight: ClientLevel = FightLevel.get() ?: return;
        if (!Enabled || Fight !== Minecraft.getInstance().level) return;
        for (Spot: BlockPos in Remaining(Fight)) WorldRenderUtil.Box(Context, AABB(Spot), SpotColor.Value, ThroughWalls.Value);
    }

    private fun Remaining(Level: ClientLevel): List<BlockPos> {
        return SPOTS.filterNot {
            Spot: BlockPos -> Level.getBlockState(Spot).isAir;
        };
    }
}