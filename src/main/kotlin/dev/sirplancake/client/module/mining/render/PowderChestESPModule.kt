package dev.sirplancake.client.module.mining.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

object PowderChestESPModule : Module {
    private const val FOUND_TEXT: String = "You uncovered a treasure chest";
    private const val REACH: Double = 12.0;
    private const val MATCH_MILLIS: Long = 3000;
    private val CODES: Regex = Regex("§.");

    override val ID: String = "powder_chest_esp";
    override val Name: String = "Powder Chest ESP";
    override val Description: String = "Highlights the treasure chests you uncover while powder mining.";
    override val Category: Int = Module.MINING;
    override val Tab: String = "Rendering";
    override var Enabled: Boolean = false;
    private val Color: IntSetting = IntSetting("color", 0x3300FF50);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(Color, Tracer, ThroughWalls);

    private val Chests: MutableSet<BlockPos> = mutableSetOf();
    private val Opened: MutableSet<BlockPos> = mutableSetOf();
    private val Placed: MutableMap<BlockPos, Long> = linkedMapOf();
    private val Messages: MutableList<Long> = mutableListOf();
    private var LastLevel: ClientLevel? = null;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to listOf(
            SettingRows.Color("Color", Color),
            SettingRows.Toggle("Tracer", Tracer),
            SettingRows.Toggle("Through Walls", ThroughWalls)
        ));
    }

    @JvmStatic
    fun OnBlockUpdate(Spot: BlockPos, State: BlockState) {
        if (!Enabled || !State.`is`(Blocks.CHEST) || Spot in Chests) return;
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return;
        if (Spot.distToCenterSqr(Player.position()) > REACH * REACH) return;
        Placed[Spot.immutable()] = System.currentTimeMillis();
        Match();
    }

    private fun Hear(Text: String) {
        if (!Enabled || !Text.startsWith(FOUND_TEXT)) return;
        Messages.add(System.currentTimeMillis());
        Match();
    }

    private fun Match() {
        val Oldest: Long = System.currentTimeMillis() - MATCH_MILLIS;
        Messages.removeIf {
            HeardAt: Long -> HeardAt < Oldest;
        };
        Placed.values.removeIf {
            PlacedAt: Long -> PlacedAt < Oldest;
        };
        while (Messages.isNotEmpty() && Placed.isNotEmpty()) {
            val Spot: BlockPos = Placed.keys.last();
            Messages.removeFirst();
            Placed.remove(Spot);
            Chests.add(Spot);
        }
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        if (!Enabled || Level == null || Level !== LastLevel) {
            Reset();
            LastLevel = Level;
            return;
        }
        Chests.removeIf {
            Spot: BlockPos -> !Level.getBlockState(Spot).`is`(Blocks.CHEST);
        };
        Opened.retainAll(Chests);
        Opened.addAll(Chests.filter {
            Spot: BlockPos -> IsOpen(Level, Spot);
        });
    }

    private fun Reset() {
        Chests.clear();
        Opened.clear();
        Placed.clear();
        Messages.clear();
    }

    private fun IsOpen(Level: ClientLevel, Spot: BlockPos): Boolean {
        val Lid: ChestBlockEntity = Level.getBlockEntity(Spot) as? ChestBlockEntity ?: return false;
        return Lid.getOpenNess(1.0f) > 0.0f;
    }

    private fun Render(Context: WorldContext) {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        if (!Enabled || Level !== LastLevel) return;
        for (Spot: BlockPos in Chests) {
            WorldRenderUtil.Chest(Context, Level, Spot, Color.Value, ThroughWalls.Value);
            if (Tracer.Value && Spot !in Opened) WorldRenderUtil.BlockTracer(Context, Level, Spot, Color.Value, ThroughWalls.Value);
        }
    }
}
