package dev.sirplancake.client.module.dungeons.automation;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.mixin.ContainerScreenAccessor;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.hypixel.OtherTerminals;
import dev.sirplancake.client.util.hypixel.Terminals;
import dev.sirplancake.client.util.hypixel.Terminals.Kind;
import dev.sirplancake.client.version.Slots;
import dev.sirplancake.client.version.Widgets;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.phys.HitResult;

object AutoTerminalsModule : Module {
    private const val AUTO: String = "Auto";
    private const val HOVER: String = "Hover";
    private const val MELODY_AUTO: String = "Auto";
    private const val MELODY_HIGHLIGHT: String = "Highlight";
    private const val MELODY_OFF: String = "Off";
    private val MODES: List<String> = listOf(AUTO, HOVER);
    private val MELODY_MODES: List<String> = listOf(MELODY_AUTO, MELODY_HIGHLIGHT, MELODY_OFF);
    private const val SHORTEST_DELAY: Int = 20;
    private const val LONGEST_DELAY: Int = 1000;
    private const val SHORTEST_RETRY: Int = 100;
    private const val LONGEST_RETRY: Int = 3000;
    private const val STUCK_MILLIS: Long = 1000L;
    private const val REOPEN_MILLIS: Long = 250L;
    private const val REOPEN_GIVE_UP: Long = 2000L;
    private const val SLOT_SIZE: Int = 16;
    private const val HIGHLIGHT: Int = 0x8055FF55.toInt();

    override val ID: String = "auto_terminals";
    override val Name: String = "Auto Terminals";
    override val Description: String = "Clicks Floor 7 terminals for you, by itself or as you hover the answers.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Automation";
    override val Added: String = "1.0.0";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val Mode: StringSetting = StringSetting("mode", AUTO);
    private val ClickDelay: IntSetting = IntSetting("click_delay", 300);
    private val HoverDelay: IntSetting = IntSetting("hover_delay", 100);
    private val RetryAfter: IntSetting = IntSetting("retry_after", 1000);
    private val MelodyMode: StringSetting = StringSetting("melody", MELODY_AUTO);
    private val FixStuck: BooleanSetting = BooleanSetting("fix_stuck", true);
    override val Stored: List<Setting<*>> = listOf(Mode, ClickDelay, HoverDelay, RetryAfter, MelodyMode, FixStuck);

    private var Current: Kind = Kind.NONE;
    private var WindowId: Int = -1;
    private var LastClick: Long = 0L;
    private var MelodyArmed: Boolean = true;
    private var PendingSlot: Int = -1;
    private var PendingSignature: String = "";
    private var PendingUntil: Long = 0L;
    private var IdleSince: Long = 0L;
    private var ReopenAt: Long = 0L;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ScreenEvents.AFTER_INIT.register {
            _: Minecraft, Opened: Screen, _: Int, _: Int ->
            if (Opened is AbstractContainerScreen<*>) Widgets.AfterDraw(Opened) {
                Graphics: GuiGraphicsExtractor -> Highlight(Opened, Graphics);
            };
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Clicking" to listOf(
            Select("Mode", Mode, MODES),
            Slider("Click Delay (ms)", ClickDelay, SHORTEST_DELAY, LONGEST_DELAY),
            Slider("Hover Delay (ms)", HoverDelay, SHORTEST_DELAY, LONGEST_DELAY),
            Slider("Retry After (ms)", RetryAfter, SHORTEST_RETRY, LONGEST_RETRY)
        ), "Extras" to listOf(
            Select("Melody", MelodyMode, MELODY_MODES),
            Fixed("Fix Stuck Terminals", SwitchWidget(FixStuck.Value) {
                Value: Boolean -> FixStuck.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT)
        ));
    }

    private fun Select(Label: String, Option: StringSetting, Options: List<String>): SettingRow {
        val Chosen: String = if (Option.Value in Options) Option.Value else Options.first();
        return Fixed(Label, SelectWidget(Options, setOf(Chosen)) {
            Picked: Set<String> -> Picked.firstOrNull()?.let {
                Value: String -> Option.Value = Value;
            };
        }, SelectWidget.WIDTH, SelectWidget.HEIGHT);
    }

    private fun Slider(Label: String, Option: IntSetting, Minimum: Int, Maximum: Int): SettingRow {
        return Filling(Label, SliderWidget(Minimum, Maximum, Option.Value.coerceIn(Minimum, Maximum)) {
            Value: Int -> Option.Value = Value;
        }, SliderWidget.HEIGHT);
    }

    private fun Tick(Game: Minecraft) {
        val Open: Screen? = Game.gui.screen();
        val Self: LocalPlayer? = Game.player;
        val Clicker: MultiPlayerGameMode? = Game.gameMode;
        if (!Enabled || Self == null || Clicker == null || !Terminals.Allowed()) {
            Reset();
            ReopenAt = 0L;
            return;
        }
        if (Open !is AbstractContainerScreen<*>) {
            Reset();
            Reopen(Game);
            return;
        }
        ReopenAt = 0L;
        val Detected: Kind = Terminals.KindOf(Open);
        if (Detected == Kind.NONE) {
            Reset();
            return;
        }
        val Menu: AbstractContainerMenu = Open.menu;
        val Now: Long = System.currentTimeMillis();
        if (Detected != Current || Menu.containerId != WindowId) {
            Reset();
            Current = Detected;
            WindowId = Menu.containerId;
            IdleSince = Now;
        }
        if (Detected == Kind.MELODY) {
            if (MelodyMode.Value == MELODY_AUTO) PressMelody(Clicker, Self, Menu);
            return;
        }
        val Answers: List<Terminals.Click> = Terminals.Answers(Menu, Detected, Terminals.TitleOf(Open));
        if (Answers.isNotEmpty() || PendingSlot >= 0) IdleSince = Now;
        if (FixStuck.Value && Now - IdleSince > STUCK_MILLIS && Terminals.HasHole(Menu)) {
            Unstick(Self, Now);
            return;
        }
        val Delay: Int = if (Mode.Value == HOVER) HoverDelay.Value else ClickDelay.Value;
        if (Now - LastClick < Delay.coerceIn(SHORTEST_DELAY, LONGEST_DELAY) || Waiting(Menu, Now)) return;
        val Next: Terminals.Click = (if (Mode.Value == HOVER) Hovered(Open, Answers) else Answers.firstOrNull()) ?: return;
        if (Next.Slot < 0 || Next.Slot >= Terminals.ContainerSize(Menu)) return;
        PendingSlot = Next.Slot;
        PendingSignature = Terminals.Signature(Menu.getSlot(Next.Slot).item);
        PendingUntil = Now + RetryAfter.Value.coerceIn(SHORTEST_RETRY, LONGEST_RETRY);
        TerminalSolverModule.Clicked(Menu, Detected, Next.Slot, true);
        Terminals.Send(Clicker, Self, Menu, Detected, Next.Slot, Next.Button);
        LastClick = Now;
    }

    private fun Unstick(Self: LocalPlayer, Now: Long) {
        ChatUtil.Send("Terminal stuck, reopening.");
        Self.closeContainer();
        Reset();
        ReopenAt = Now + REOPEN_MILLIS;
    }

    private fun Reopen(Game: Minecraft) {
        if (ReopenAt == 0L) return;
        val Now: Long = System.currentTimeMillis();
        if (Now - ReopenAt > REOPEN_GIVE_UP) {
            ReopenAt = 0L;
            return;
        }
        if (Now < ReopenAt || Game.hitResult?.type != HitResult.Type.ENTITY) return;
        KeyMapping.click(KeyMappingHelper.getBoundKeyOf(Game.options.keyUse));
        ReopenAt = 0L;
    }

    private fun Hovered(Open: AbstractContainerScreen<*>, Answers: List<Terminals.Click>): Terminals.Click? {
        val Index: Int = TerminalSolverModule.HoveredSlot(Open) ?: OtherTerminals.HoveredSlot() ?: run {
            val Over: Slot = Slots.Hovered(Open) ?: return null;
            Open.menu.slots.indexOf(Over);
        };
        return Answers.firstOrNull {
            Each: Terminals.Click -> Each.Slot == Index;
        };
    }

    @JvmStatic
    fun OnSlotUpdate() {
        val Game: Minecraft = Minecraft.getInstance();
        val Self: LocalPlayer = Game.player ?: return;
        val Clicker: MultiPlayerGameMode = Game.gameMode ?: return;
        val Open: Screen? = Game.gui.screen();
        if (!Enabled || MelodyMode.Value != MELODY_AUTO || !Terminals.Allowed() || Open !is AbstractContainerScreen<*>) return;
        if (Current != Kind.MELODY || Open.menu.containerId != WindowId) return;
        PressMelody(Clicker, Self, Open.menu);
    }

    private fun PressMelody(Clicker: MultiPlayerGameMode, Self: LocalPlayer, Menu: AbstractContainerMenu) {
        val Button: Int = Terminals.MelodyButton(Menu);
        if (Button < 0) {
            MelodyArmed = true;
            return;
        }
        if (!MelodyArmed) return;
        Terminals.Send(Clicker, Self, Menu, Kind.MELODY, Button, Terminals.LEFT_BUTTON);
        LastClick = System.currentTimeMillis();
        MelodyArmed = false;
    }

    private fun Highlight(Open: AbstractContainerScreen<*>, Graphics: GuiGraphicsExtractor) {
        if (!Enabled || MelodyMode.Value != MELODY_HIGHLIGHT || !Terminals.Allowed() || TerminalSolverModule.Handles(Open)) return;
        if (Terminals.KindOf(Open) != Kind.MELODY) return;
        val Button: Int = Terminals.MelodyButton(Open.menu);
        if (Button < 0) return;
        val Position: ContainerScreenAccessor = Open as ContainerScreenAccessor;
        val Target: Slot = Open.menu.getSlot(Button);
        val X: Int = Position.LeftPos() + Target.x;
        val Y: Int = Position.TopPos() + Target.y;
        Graphics.fill(X, Y, X + SLOT_SIZE, Y + SLOT_SIZE, HIGHLIGHT);
    }

    private fun Waiting(Menu: AbstractContainerMenu, Now: Long): Boolean {
        if (PendingSlot < 0) return false;
        val Gone: Boolean = PendingSlot >= Menu.slots.size;
        val Changed: Boolean = Gone || (!Menu.getSlot(PendingSlot).item.isEmpty && Terminals.Signature(Menu.getSlot(PendingSlot).item) != PendingSignature);
        if (!Changed && Now < PendingUntil) return true;
        PendingSlot = -1;
        return false;
    }

    private fun Reset() {
        Current = Kind.NONE;
        WindowId = -1;
        MelodyArmed = true;
        PendingSlot = -1;
        PendingSignature = "";
        PendingUntil = 0L;
    }
}