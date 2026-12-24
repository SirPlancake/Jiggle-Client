package dev.sirplancake.client.module.dungeons.automation;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.misc.automation.ExperimentMenu;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import dev.sirplancake.client.util.hypixel.map.CurrentRoom;
import dev.sirplancake.client.util.hypixel.map.DungeonMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

object AutoLoadoutModule : Module {
    private const val EQUIPPED: String = "You equipped ";
    private const val NECRON: String = "[BOSS] Necron:";
    private const val MENU: String = "loadout";
    private const val COMMAND: String = "loadout";
    private const val NAME_LENGTH: Int = 32;
    private const val INPUT_WIDTH: Int = 180;
    private const val INPUT_HEIGHT: Int = 36;
    private const val LEFT_BUTTON: Int = 0;
    private const val CLOSE_WAIT: Long = 600L;
    private const val TIMEOUT: Long = 4000L;
    private const val RETRY_WAIT: Long = 1000L;
    private const val MAX_TRIES: Int = 3;
    private const val GRID_MIN: Double = -200.0;
    private const val GRID_MARGIN: Double = 4.0;
    private const val GRID_MAX: Double = -8.0;
    private const val OFF_GRID_TICKS: Int = 5;
    private val CODES: Regex = Regex("§.");

    override val ID: String = "auto_loadout";
    override val Name: String = "Auto Loadout";
    override val Description: String = "Equips loadouts when you enter a dungeon, go through the boss portal and when Necron spawns.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val OnStart: BooleanSetting = BooleanSetting("on_start", true);
    private val StartLoadout: StringSetting = StringSetting("start_name", "");
    private val OnBoss: BooleanSetting = BooleanSetting("on_boss", true);
    private val BossLoadout: StringSetting = StringSetting("boss_name", "");
    private val OnNecron: BooleanSetting = BooleanSetting("on_necron", false);
    private val NecronLoadout: StringSetting = StringSetting("necron_name", "");
    private val StartDelay: IntSetting = IntSetting("start_delay", 2000);
    private val TriggerDelay: IntSetting = IntSetting("trigger_delay", 0);
    private val ClickDelay: IntSetting = IntSetting("click_delay", 150);
    private val CloseMenu: BooleanSetting = BooleanSetting("close_menu", true);
    private val Notify: BooleanSetting = BooleanSetting("notify", false);
    override val Stored: List<Setting<*>> = listOf(OnStart, StartLoadout, OnBoss, BossLoadout, OnNecron, NecronLoadout, StartDelay, TriggerDelay, ClickDelay, CloseMenu, Notify);

    private var Pending: String = "";
    private var AskedAt: Long = 0L;
    private var DueAt: Long = 0L;
    private var Sent: Boolean = false;
    private var Tries: Int = 0;
    private var OpenedAt: Long = 0L;
    private var ClickedAt: Long = 0L;
    private var BossDone: Boolean = false;
    private var NecronDone: Boolean = false;
    private var SeenGrid: Boolean = false;
    private var OffGrid: Int = 0;
    private var EnteredAt: Long = 0L;
    private var StartDone: Boolean = false;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, ""));
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Loadouts" to listOf(
            Switch("On Start", OnStart),
            Input("Start Loadout", StartLoadout),
            Switch("On Boss", OnBoss),
            Input("Boss Loadout", BossLoadout),
            Switch("On Necron", OnNecron),
            Input("Necron Loadout", NecronLoadout)
        ), "Options" to listOf(
            Slider("Start Delay (ms)", StartDelay, 0, 10000),
            Slider("Equip Delay (ms)", TriggerDelay, 0, 5000),
            Slider("Click Delay (ms)", ClickDelay, 50, 1000),
            Switch("Close Menu", CloseMenu),
            Switch("Notify", Notify)
        ));
    }

    private fun Switch(Label: String, Option: BooleanSetting): SettingRow {
        return Fixed(Label, SwitchWidget(Option.Value) {
            Value: Boolean -> Option.Value = Value;
        }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT);
    }

    private fun Slider(Label: String, Option: IntSetting, Minimum: Int, Maximum: Int): SettingRow {
        return Filling(Label, SliderWidget(Minimum, Maximum, Option.Value.coerceIn(Minimum, Maximum)) {
            Value: Int -> Option.Value = Value;
        }, SliderWidget.HEIGHT);
    }

    private fun Input(Label: String, Option: StringSetting): SettingRow {
        val Field: InputWidget = InputWidget(Option.Value, NAME_LENGTH, {
            _: Char -> true;
        }, {
            Value: String -> Option.Value = Value;
        });
        Field.Placeholder = "Loadout name";
        return Fixed(Label, Field, INPUT_WIDTH, INPUT_HEIGHT);
    }

    private fun Hear(Text: String) {
        if (!Enabled) return;
        if (Pending.isNotEmpty() && Text.startsWith(EQUIPPED)) Finish();
        if (!Text.startsWith(NECRON) || NecronDone || !HypixelUtil.IsDungeon()) return;
        NecronDone = true;
        if (OnNecron.Value) Request(NecronLoadout.Value);
    }

    private fun Tick(Game: Minecraft) {
        val Player: LocalPlayer? = Game.player;
        if (!Enabled || Player == null || !HypixelUtil.IsDungeon()) {
            Pending = "";
            BossDone = false;
            NecronDone = false;
            SeenGrid = false;
            OffGrid = 0;
            EnteredAt = 0L;
            StartDone = false;
            return;
        }
        val Now: Long = System.currentTimeMillis();
        if (EnteredAt == 0L) EnteredAt = Now;
        val Boss: Boolean = InBoss(Player);
        if (!StartDone && Now - EnteredAt > StartDelay.Value && InRooms(Player)) {
            StartDone = true;
            if (OnStart.Value) Request(StartLoadout.Value);
        }
        if (Boss && !BossDone) {
            BossDone = true;
            Pending = "";
            if (OnBoss.Value) Request(BossLoadout.Value);
        }
        if (Pending.isNotEmpty()) Work(Now);
    }

    private fun InRooms(Player: LocalPlayer): Boolean {
        return !DungeonScore.InBoss && DungeonMap.IsRoomCell(CurrentRoom.CellOf(Player));
    }

    private fun InBoss(Player: LocalPlayer): Boolean {
        val OnGrid: Boolean = Player.x >= GRID_MIN - GRID_MARGIN && Player.x < GRID_MAX + GRID_MARGIN && Player.z >= GRID_MIN - GRID_MARGIN && Player.z < GRID_MAX + GRID_MARGIN;
        if (OnGrid) SeenGrid = true;
        OffGrid = if (OnGrid || !SeenGrid) 0 else OffGrid + 1;
        return OffGrid >= OFF_GRID_TICKS && DungeonScore.WatcherDone;
    }

    private fun Request(Loadout: String) {
        if (Loadout.isBlank()) return;
        Pending = Loadout.trim();
        DueAt = System.currentTimeMillis() + TriggerDelay.Value;
        Sent = false;
        Tries = 0;
        OpenedAt = 0L;
        ClickedAt = 0L;
    }

    private fun Open(Now: Long) {
        val MenuOpen: Boolean = IsMenuOpen();
        if (Now < DueAt || (ExperimentMenu.Screen() != null && !MenuOpen)) return;
        if (!MenuOpen) Minecraft.getInstance().player?.connection?.sendCommand(COMMAND);
        AskedAt = Now;
        Sent = true;
        Tries++;
    }

    private fun Retry(Now: Long) {
        if (Tries >= MAX_TRIES) {
            Fail("Loadout menu didn't open.");
            return;
        }
        Sent = false;
        OpenedAt = 0L;
        DueAt = Now + RETRY_WAIT;
    }

    private fun IsMenuOpen(): Boolean {
        return ExperimentMenu.Title().lowercase().contains(MENU);
    }

    private fun Work(Now: Long) {
        if (!Sent) {
            Open(Now);
            return;
        }
        if (ClickedAt != 0L) {
            if (Now - ClickedAt > CLOSE_WAIT) Finish();
            return;
        }
        if (Now - AskedAt > TIMEOUT) {
            Retry(Now);
            return;
        }
        if (!IsMenuOpen() || !Loaded()) return;
        if (OpenedAt == 0L) OpenedAt = Now;
        if (Now - OpenedAt < ClickDelay.Value) return;
        Pick(Now);
    }

    private fun Pick(Now: Long) {
        val Target: Int = Find(Pending);
        if (Target == -1) {
            Fail(Pending + " not found.");
            return;
        }
        if (IsEquipped(ExperimentMenu.StackAt(Target))) {
            Finish();
            return;
        }
        Click(Target);
        ClickedAt = Now;
        if (Notify.Value) ChatUtil.Send("Equipped " + Pending + ".");
    }

    private fun Find(Loadout: String): Int {
        val Slots: List<Slot> = ExperimentMenu.Slots();
        val Exact: Int = Slots.indexOfFirst {
            Entry: Slot -> ExperimentMenu.Name(Entry.item).trim().equals(Loadout, true);
        };
        if (Exact != -1) return Exact;
        return Slots.indexOfFirst {
            Entry: Slot -> ExperimentMenu.Name(Entry.item).contains(Loadout, true);
        };
    }

    private fun IsEquipped(Stack: ItemStack): Boolean {
        val Lore: List<String> = ExperimentMenu.Lore(Stack);
        val Equipped: Boolean = Lore.any {
            Line: String -> Line.contains("equipped", true);
        };
        val Equippable: Boolean = Lore.any {
            Line: String -> Line.contains("click to equip", true);
        };
        return Equipped && !Equippable;
    }

    private fun Loaded(): Boolean {
        return ExperimentMenu.Slots().any {
            Entry: Slot -> !ExperimentMenu.IsFiller(Entry.item);
        };
    }

    private fun Click(Index: Int) {
        val Game: Minecraft = Minecraft.getInstance();
        val Open: AbstractContainerScreen<*> = ExperimentMenu.Screen() ?: return;
        val Player: LocalPlayer = Game.player ?: return;
        val Mode: MultiPlayerGameMode = Game.gameMode ?: return;
        val Slots: List<Slot> = ExperimentMenu.Slots();
        if (Index !in Slots.indices) return;
        Mode.handleContainerInput(Open.menu.containerId, Slots[Index].index, LEFT_BUTTON, ContainerInput.PICKUP, Player);
    }

    private fun Fail(Why: String) {
        ChatUtil.Send(Why);
        Finish();
    }

    private fun Finish() {
        Pending = "";
        if (CloseMenu.Value && IsMenuOpen()) ExperimentMenu.Close();
    }
}
