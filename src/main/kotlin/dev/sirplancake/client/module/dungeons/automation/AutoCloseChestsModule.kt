package dev.sirplancake.client.module.dungeons.automation;

import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.Terminals;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

object AutoCloseChestsModule : Module {
    private const val LONGEST_DELAY: Int = 1000;
    private const val CLICK_MILLIS: Long = 1500L;
    private val TITLES: Set<String> = setOf("", "Chest", "Large Chest");
    private val ROW_COUNTS: Set<Int> = setOf(3, 6);

    override val ID: String = "auto_close_chests";
    override val Name: String = "Auto Close Chests";
    override val Description: String = "Closes secret chests as soon as they open.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Automation";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val Delay: IntSetting = IntSetting("delay", 30);
    override val Stored: List<Setting<*>> = listOf(Delay);

    private var Checked: Screen? = null;
    private var Closing: Screen? = null;
    private var CloseAt: Long = 0L;
    private var ClickedAt: Long = 0L;

    override fun Register() {
        UseBlockCallback.EVENT.register {
            _: Player, World: Level, _: InteractionHand, Hit: BlockHitResult ->
            if (World.isClientSide && IsChest(World, Hit.blockPos)) ClickedAt = System.currentTimeMillis();
            InteractionResult.PASS;
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Chests" to listOf(SettingRows.Slider("Delay (ms)", Delay, 0, LONGEST_DELAY)));
    }

    private fun Tick(Game: Minecraft) {
        val Open: Screen? = Game.gui.screen();
        val Now: Long = System.currentTimeMillis();
        if (Open !== Checked) {
            Checked = Open;
            Closing = if (IsSecret(Open, Now)) Open else null;
            CloseAt = Now + Delay.Value.coerceIn(0, LONGEST_DELAY);
        }
        if (Closing == null || Now < CloseAt) return;
        Closing = null;
        Game.player?.closeContainer();
    }

    private fun IsSecret(Open: Screen?, Now: Long): Boolean {
        if (!Enabled || Open !is ContainerScreen || Now - ClickedAt > CLICK_MILLIS || !Dungeon.IsDungeon()) return false;
        ClickedAt = 0L;
        return Terminals.TitleOf(Open) in TITLES && Open.menu.rowCount in ROW_COUNTS;
    }

    private fun IsChest(World: Level, Spot: BlockPos): Boolean {
        val State: BlockState = World.getBlockState(Spot);
        return State.`is`(Blocks.CHEST) || State.`is`(Blocks.TRAPPED_CHEST);
    }
}
