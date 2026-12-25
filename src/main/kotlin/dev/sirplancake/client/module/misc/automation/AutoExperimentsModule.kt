package dev.sirplancake.client.module.misc.automation;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.misc.automation.ExperimentSolver.Result;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.HypixelUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

object AutoExperimentsModule : Module {
    private enum class Step {
        IDLE,
        OPEN_TABLE,
        CHOOSE_GAME,
        CHOOSE_TIER,
        PLAYING,
        FINISHING,
        RENEWING,
        BUYING_BOTTLES
    }

    private const val PREFIX: String = "Auto Experiments: ";
    private const val TABLE: String = "Experimentation Table";
    private const val OVER: String = "Experiment Over";
    private const val REWARDS: String = " Rewards";
    private const val TIMEOUT: Long = 5000L;
    private const val SETTLE: Long = 400L;
    private const val OVER_WAIT: Long = 1500L;
    private const val CLOSE_WAIT: Long = 500L;
    private const val FINISH_WAIT: Long = 3000L;
    private const val LEVEL_WAIT: Long = 6000L;
    private const val RENEW_WAIT: Long = 1500L;
    private const val CHARGE_WAIT: Long = 30_000L;
    private const val BOTTLE_LIMIT: Int = 100;
    private const val OVER_SLOT: Int = 11;
    private const val MILLION: Long = 1_000_000L;
    private const val THOUSAND: Long = 1_000L;
    private const val BOTTLE: String = "Experience Bottle";
    private const val TITANIC: String = "Titanic " + BOTTLE;
    private const val MILLIS: Long = 1000L;
    private const val DAY_WAIT: Long = 72_000_000L;
    private const val REOPEN_WAIT: Long = 500L;
    private const val REOPEN_RETRY: Long = 1500L;
    private const val USE_MILLIS: Long = 5000L;
    private const val TABLE_REACH: Double = 2.5;
    private const val LOOK_WAIT: Long = 4000L;
    private const val TABLE_WAIT: Long = 60_000L;
    private const val LOADED_WAIT: Long = 300L;
    private const val STAKES: String = "Stakes";
    private const val TIER_WEIGHT: Int = 1000;
    private val SERIES: Regex = Regex("Series of (\\d+)");
    private val START_COST: Regex = Regex("Starting cost: ([\\d,]+)");
    private val TIERS: List<String> = listOf("Beginner", "High", "Grand", "Supreme", "Transcendent", "Metaphysical");
    private val GAMES: List<String> = listOf("Chronomatron", "Ultrasequencer", "Superpairs");
    private val BLOCKERS: List<String> = listOf("Already", "Locked", "Come back", "Not enough");
    private val COINS: Regex = Regex("([\\d,]+(?:\\.\\d+)?)\\s*([kKmMbB])?\\s*[Cc]oins");
    private val RENEWED: Regex = Regex("renewed (\\d+)/(\\d+)");
    private val RENEWED_COUNT: Regex = Regex("renewed (\\d+)/");
    private val CHARGE_COUNT: Regex = Regex("You bought a bonus charge for the Experimentation Table!(?: \\((\\d+)/)?");
    private val WAITING: List<String> = listOf("cooldown", "practice", "already", "come back");

    override val ID: String = "auto_experiments";
    override val Name: String = "Auto Experiments";
    override val Description: String = "Plays Chronomatron, Ultrasequencer and Superpairs at the Experimentation Table, then renews and buys bottles if you let it.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Automation";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val Chronomatron: BooleanSetting = BooleanSetting("chronomatron", true);
    private val Ultrasequencer: BooleanSetting = BooleanSetting("ultrasequencer", true);
    private val Superpairs: BooleanSetting = BooleanSetting("superpairs", true);
    internal val MaximizeXP: BooleanSetting = BooleanSetting("maximize_xp", false);
    internal val Serums: IntSetting = IntSetting("serums", 0);
    internal val ChronomatronRound: IntSetting = IntSetting("chronomatron_round", 12);
    internal val UltrasequencerRound: IntSetting = IntSetting("ultrasequencer_round", 9);
    internal val AvoidXP: BooleanSetting = BooleanSetting("avoid_xp", true);
    private val ClickDelay: IntSetting = IntSetting("click_delay", 250);
    private val Renew: BooleanSetting = BooleanSetting("renew", false);
    private val Renewals: IntSetting = IntSetting("renewals", 1);
    private val Bottles: BooleanSetting = BooleanSetting("bottles", true);
    private val Budget: IntSetting = IntSetting("budget", 3);
    private val StopOnClose: BooleanSetting = BooleanSetting("stop_on_close", true);
    private val CloseWhenDone: BooleanSetting = BooleanSetting("close_when_done", true);
    override val Stored: List<Setting<*>> = listOf(Chronomatron, Ultrasequencer, Superpairs, MaximizeXP, Serums, ChronomatronRound, UltrasequencerRound, AvoidXP, ClickDelay, Renew, Renewals, Bottles, Budget, StopOnClose, CloseWhenDone);

    private val Solvers: List<ExperimentSolver> = listOf(SequenceSolver(SequenceSolver.Kind.CHRONOMATRON), SequenceSolver(SequenceSolver.Kind.ULTRASEQUENCER), SuperpairsSolver());
    private val Played: MutableSet<String> = linkedSetOf();
    private var Current: Step = Step.IDLE;
    private var Active: ExperimentSolver? = null;
    private var Chosen: String? = null;
    private var StepSince: Long = 0L;
    private var NextClickAt: Long = 0L;
    private var TableWasOpen: Boolean = false;
    private var Worked: Boolean = false;
    internal var TargetSeries: Int = 0
        private set;
    private var RenewalsUsed: Int = 0;
    private var CountedAt: Long = 0L;
    private var GamesUsed: Boolean = false;
    private var DayChecked: Boolean = false;
    private var DayStartedAt: Long = 0L;
    private var LimitSaid: Int = 0;
    private var BudgetSaid: Int = 0;
    private var RenewStep: Int = 0;
    private var RenewedBefore: Int = -1;
    private var NeedBottles: Boolean = false;
    private var BottleClicked: Boolean = false;
    private var BudgetUsed: Boolean = false;
    private var BuyingFailed: Boolean = false;
    private var LastBuyAt: Long = 0L;
    private var LevelBeforeBuy: Int = 0;
    private var LevelGoal: Int = 0;
    private var CoinsSpent: Long = 0L;
    private var Purchases: Int = 0;
    private var OverClickedAt: Long = 0L;
    private var OverSince: Long = 0L;
    private var UsedAt: Long = 0L;
    private var ClickedSpot: Vec3? = null;
    private var ClickedAt: Long = 0L;
    private var TableSpot: Vec3? = null;
    private var AskedToLook: Boolean = false;
    private var TierLook: String = "";
    private var TierLookAt: Long = 0L;
    private var CooldownSeen: Boolean = false;
    private var RenewedSeen: Boolean = false;

    override fun Register() {
        UseBlockCallback.EVENT.register {
            _: Player, World: Level, _: InteractionHand, Hit: BlockHitResult ->
            if (World.isClientSide) RememberClick(Vec3.atCenterOf(Hit.blockPos));
            InteractionResult.PASS;
        };
        UseEntityCallback.EVENT.register {
            _: Player, World: Level, _: InteractionHand, Target: Entity, _: EntityHitResult? ->
            if (World.isClientSide) RememberClick(Target.boundingBox.center);
            InteractionResult.PASS;
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Games" to listOf(
            Switch("Chronomatron", Chronomatron),
            Switch("Ultrasequencer", Ultrasequencer),
            Switch("Superpairs", Superpairs),
            Switch("Maximize XP", MaximizeXP),
            Slider("Serums", Serums, 0, 3),
            Slider("Chrono Round", ChronomatronRound, 1, 20),
            Slider("Ultra Round", UltrasequencerRound, 1, 20),
            Switch("Avoid XP Pairs", AvoidXP)
        ), "Automation" to listOf(
            Slider("Delay (ms)", ClickDelay, 100, 800),
            Switch("Renew With Bits", Renew),
            Slider("Renewals", Renewals, 1, 3),
            Switch("Buy Bottles", Bottles),
            Slider("Budget (M)", Budget, 1, 50),
            Switch("Stop When Closed", StopOnClose),
            Switch("Close When Done", CloseWhenDone)
        ));
    }

    @JvmStatic
    fun OnManualClose() {
        if (Current == Step.IDLE) return;
        if (Current == Step.OPEN_TABLE && !IsEndScreen(ExperimentMenu.Title())) return;
        Stop("Stopped, you closed the menu.");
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

    private fun Hear(Text: String) {
        CHARGE_COUNT.find(Text)?.let(::HearCharge);
        if (Text.contains("This experiment is on cooldown") || Text.contains("only play practice mode")) CooldownSeen = true;
    }

    private fun HearCharge(Match: MatchResult) {
        RenewedSeen = true;
        val Used: Int = Match.groupValues[1].toIntOrNull() ?: return;
        if (Used <= RenewalsUsed && System.currentTimeMillis() - CountedAt > CHARGE_WAIT) StartDay();
        CountRenewal(Used);
    }

    private fun Tick(Game: Minecraft) {
        if (Game.player == null || Game.level == null) return;
        val Now: Long = System.currentTimeMillis();
        val TableOpen: Boolean = ExperimentMenu.Title().startsWith(TABLE);
        val JustOpened: Boolean = TableOpen && !TableWasOpen;
        TableWasOpen = TableOpen;
        if (JustOpened) RememberTable(Game, Now);
        if (!Enabled || !HypixelUtil.IsSkyBlock()) {
            if (Current != Step.IDLE) Stop("Stopped.");
            return;
        }
        if (CooldownSeen) {
            CooldownSeen = false;
            if (Current != Step.IDLE && Chosen != null) SkipCooldown();
        }
        if (Current == Step.IDLE) {
            if (JustOpened) Start(Now);
            return;
        }
        Run(Game, Now, Now >= NextClickAt);
    }

    private fun Run(Game: Minecraft, Now: Long, CanClick: Boolean) {
        when (Current) {
            Step.OPEN_TABLE -> OpenTable(Game, Now);
            Step.CHOOSE_GAME -> ChooseGame(CanClick, Now);
            Step.CHOOSE_TIER -> ChooseTier(CanClick, Now);
            Step.PLAYING -> Play(CanClick, Now);
            Step.FINISHING -> Finish(Now);
            Step.RENEWING -> BuyRenewal(Game, CanClick, Now);
            Step.BUYING_BOTTLES -> BuyBottles(Game, CanClick, Now);
            Step.IDLE -> {
            };
        }
    }

    private fun Start(Now: Long) {
        Played.clear();
        Played.addAll(GAMES.filterNot(::Wanted));
        Active = null;
        Chosen = null;
        Worked = false;
        DayChecked = false;
        NeedBottles = false;
        BottleClicked = BottleClicked && Now - LastBuyAt < LEVEL_WAIT;
        BudgetUsed = false;
        BuyingFailed = false;
        LevelGoal = 0;
        Purchases = 0;
        Log("started");
        Move(Step.CHOOSE_GAME);
    }

    private fun Stop(Why: String?) {
        if (Current != Step.IDLE && Why != null) Say(Why);
        Current = Step.IDLE;
        Active = null;
        Chosen = null;
    }

    private fun Finished() {
        Done(if (Worked) "All done!" else null);
    }

    private fun Done(Why: String?) {
        if (CloseWhenDone.Value && Worked) ExperimentMenu.Close();
        Stop(Why);
    }

    private fun Wanted(Game: String): Boolean {
        return when (Game) {
            "Chronomatron" -> Chronomatron.Value;
            "Ultrasequencer" -> Ultrasequencer.Value;
            else -> Superpairs.Value;
        };
    }

    private fun OpenTable(Game: Minecraft, Now: Long) {
        if (ExperimentMenu.Title().startsWith(TABLE)) {
            Move(Step.CHOOSE_GAME);
            return;
        }
        if (Now - StepSince > TABLE_WAIT) {
            Log("gave up waiting for the table");
            Stop(null);
            return;
        }
        if (ClickOver(Now) || Game.gui.screen() != null) return;
        if (Now - StepSince < REOPEN_WAIT || Now - UsedAt < REOPEN_RETRY) return;
        if (LooksAtTable(Game)) {
            UsedAt = Now;
            KeyMapping.click(KeyMappingHelper.getBoundKeyOf(Game.options.keyUse));
            return;
        }
        if (AskedToLook || Now - StepSince < LOOK_WAIT) return;
        AskedToLook = true;
        Log("the crosshair is on " + Describe(Game) + ", the table was at " + TableSpot);
        Say("Look at the Experimentation Table to carry on.");
    }

    private fun LooksAtTable(Game: Minecraft): Boolean {
        val Aimed: Vec3 = AimedSpot(Game) ?: return false;
        val Known: Vec3? = TableSpot;
        if (Known != null && Aimed.distanceTo(Known) <= TABLE_REACH) return true;
        val Hit: HitResult? = Game.hitResult;
        return Hit is BlockHitResult && Game.level?.getBlockState(Hit.blockPos)?.`is`(Blocks.ENCHANTING_TABLE) == true;
    }

    private fun AimedSpot(Game: Minecraft): Vec3? {
        val Hit: HitResult = Game.hitResult ?: return null;
        if (Hit.type == HitResult.Type.MISS) return null;
        if (Hit is EntityHitResult) return Hit.entity.boundingBox.center;
        return if (Hit is BlockHitResult) Vec3.atCenterOf(Hit.blockPos) else null;
    }

    private fun RememberClick(Spot: Vec3) {
        ClickedSpot = Spot;
        ClickedAt = System.currentTimeMillis();
    }

    private fun RememberTable(Game: Minecraft, Now: Long) {
        TableSpot = (if (Now - ClickedAt <= USE_MILLIS) ClickedSpot else AimedSpot(Game)) ?: return;
        Log("table opened at " + TableSpot + ", the crosshair is on " + Describe(Game));
    }

    private fun Describe(Game: Minecraft): String {
        val Hit: HitResult? = Game.hitResult;
        if (Hit is EntityHitResult) return Hit.entity.type.toString() + " at " + Hit.entity.boundingBox.center;
        if (Hit !is BlockHitResult || Hit.type == HitResult.Type.MISS) return "nothing";
        return Game.level?.getBlockState(Hit.blockPos)?.block.toString() + " at " + Hit.blockPos;
    }

    private fun ClickOver(Now: Long): Boolean {
        if (!IsEndScreen(ExperimentMenu.Title())) return false;
        if (Now - OverClickedAt < OVER_WAIT) return true;
        val Slots: List<Slot> = ExperimentMenu.Slots();
        val Loaded: Boolean = Slots.any {
            Entry: Slot -> !ExperimentMenu.IsFiller(Entry.item);
        };
        if (!Loaded) return true;
        if (OverSince == 0L) OverSince = Now;
        if (Now - OverSince < SETTLE) return true;
        val Target: Int = OverTarget(Slots);
        if (Target == -1) return true;
        ExperimentMenu.Click(Target);
        OverClickedAt = Now;
        OverSince = 0L;
        return true;
    }

    private fun IsEndScreen(Title: String): Boolean {
        return Title.startsWith(OVER, true) || GAMES.any {
            Game: String -> Title.startsWith(Game) && Title.endsWith(REWARDS);
        };
    }

    private fun OverTarget(Slots: List<Slot>): Int {
        if (OVER_SLOT in Slots.indices && !ExperimentMenu.IsFiller(Slots[OVER_SLOT].item)) return OVER_SLOT;
        val Back: Int = ExperimentMenu.FindName("Back");
        if (Back != -1) return Back;
        return Slots.indexOfFirst {
            Entry: Slot -> !ExperimentMenu.IsFiller(Entry.item);
        };
    }

    private fun ChooseGame(CanClick: Boolean, Now: Long) {
        if (!ExperimentMenu.Title().startsWith(TABLE)) {
            if (Closed()) Stop("Menu closed.");
            else if (TimedOut(Now)) Move(Step.OPEN_TABLE);
            return;
        }
        if (!CanClick || Now - StepSince < SETTLE) return;
        FollowDay(Now);
        if (NeedBottles) {
            OpenBottles();
            return;
        }
        GAMES.forEach {
            Game: String ->
            if (Game !in Played && TryGame(Game)) return;
        };
        if (Renew.Value && RenewalsUsed < Renewals.Value) {
            Move(Step.RENEWING);
            return;
        }
        if (Renew.Value) ReachLimit();
        else Finished();
    }

    private fun ReachLimit() {
        val Said: Boolean = Worked || LimitSaid == Renewals.Value;
        LimitSaid = Renewals.Value;
        if (Said) Finished();
        else Done("Renewal limit reached.");
    }

    private fun FollowDay(Now: Long) {
        val Found: List<ItemStack> = GAMES.map {
            Game: String -> ExperimentMenu.StackAt(ExperimentMenu.FindName(Game));
        }.filterNot(ItemStack::isEmpty);
        if (Found.isEmpty()) return;
        val Fresh: Boolean = Found.none(::IsWaiting);
        val Shown: Int = RenewedCount(ExperimentMenu.StackAt(ExperimentMenu.FindName("Renew")));
        if (!DayChecked && IsNewDay(Now, Fresh, Shown)) StartDay();
        DayChecked = true;
        if (Shown > RenewalsUsed) CountRenewal(Shown);
        if (!Fresh) GamesUsed = true;
    }

    private fun IsNewDay(Now: Long, Fresh: Boolean, Shown: Int): Boolean {
        if (DayStartedAt != 0L && Now - DayStartedAt > DAY_WAIT) return true;
        if (Shown > 0) return Shown < RenewalsUsed;
        return Fresh && (GamesUsed || (Shown == 0 && RenewalsUsed > 0));
    }

    private fun StartDay() {
        RenewalsUsed = 0;
        GamesUsed = false;
        DayStartedAt = 0L;
        CoinsSpent = 0L;
        LimitSaid = 0;
        BudgetSaid = 0;
    }

    private fun CountRenewal(Used: Int) {
        RenewalsUsed = Used;
        CountedAt = System.currentTimeMillis();
        GamesUsed = false;
        UseDay();
    }

    private fun UseDay() {
        if (DayStartedAt == 0L) DayStartedAt = System.currentTimeMillis();
    }

    private fun IsWaiting(Stack: ItemStack): Boolean {
        return ExperimentMenu.Lore(Stack).any {
            Line: String -> WAITING.any {
                Word: String -> Line.contains(Word, true);
            };
        };
    }

    private fun TryGame(Game: String): Boolean {
        val Slot: Int = ExperimentMenu.FindName(Game);
        if (Slot == -1) return false;
        if (!IsPlayable(ExperimentMenu.StackAt(Slot))) {
            Played.add(Game);
            return false;
        }
        Chosen = Game;
        ClickAndWait(Slot);
        Move(Step.CHOOSE_TIER);
        return true;
    }

    private fun OpenBottles() {
        val Slot: Int = ExperimentMenu.FindName("Experience Bottles");
        if (Slot == -1) {
            Done("No bottles button.");
            return;
        }
        ClickAndWait(Slot);
        Move(Step.BUYING_BOTTLES);
    }

    private fun ChooseTier(CanClick: Boolean, Now: Long) {
        val Title: String = ExperimentMenu.Title();
        val Solver: ExperimentSolver? = Solvers.firstOrNull {
            Entry: ExperimentSolver -> Title.startsWith(Entry.Prefix);
        };
        if (Solver != null) {
            Solver.Reset();
            Active = Solver;
            Worked = true;
            Say("Playing " + Chosen + ".");
            Move(Step.PLAYING);
            return;
        }
        if (Title.isEmpty() && Closed()) {
            Stop("Menu closed.");
            return;
        }
        if (Title.startsWith(TABLE) || Title.isEmpty()) {
            if (TimedOut(Now)) Move(Step.OPEN_TABLE);
            return;
        }
        if (!Title.contains(STAKES) && !Title.contains(Chosen ?: STAKES)) {
            if (TimedOut(Now)) Stop("Another menu is open.");
            return;
        }
        if (!CanClick) return;
        val Slots: List<Slot> = ExperimentMenu.Slots();
        if (Now - StepSince < SETTLE || !TiersLoaded(Slots, Now)) {
            if (TimedOut(Now)) BackToTable();
            return;
        }
        PickTier(Slots);
    }

    private fun TiersLoaded(Slots: List<Slot>, Now: Long): Boolean {
        val Look: String = Slots.filter {
            Entry: Slot -> IsEntry(Entry.item);
        }.joinToString("|") {
            Entry: Slot -> ExperimentMenu.Name(Entry.item) + ExperimentMenu.Lore(Entry.item);
        };
        if (Look != TierLook) {
            TierLook = Look;
            TierLookAt = Now;
        }
        return Look.isNotEmpty() && Now - TierLookAt >= LOADED_WAIT;
    }

    private fun MaxSeries(Stack: ItemStack): Int {
        return ExperimentMenu.Lore(Stack).mapNotNull {
            Line: String -> SERIES.find(Line)?.groupValues?.get(1)?.toIntOrNull();
        }.maxOrNull() ?: 0;
    }

    private fun CanPlay(Stack: ItemStack): Boolean {
        return ExperimentMenu.LoreHas(Stack, "Click to play");
    }

    private fun TierRank(Stack: ItemStack, Index: Int): Int {
        val Name: String = ExperimentMenu.Name(Stack);
        val Rank: Int = TIERS.indexOfFirst {
            Tier: String -> Name.contains(Tier, true);
        };
        return (Rank + 1) * TIER_WEIGHT + Index;
    }

    private fun PickTier(Slots: List<Slot>) {
        val Tiers: List<Int> = Slots.indices.filter {
            Index: Int -> IsEntry(Slots[Index].item) && !ExperimentMenu.Name(Slots[Index].item).contains("practice", true);
        };
        Tiers.forEach {
            Index: Int -> JiggleClient.LOGGER.info("Auto Experiments: tier slot {} \"{}\" {}", Index, ExperimentMenu.Name(Slots[Index].item), ExperimentMenu.Lore(Slots[Index].item));
        };
        val Top: Int? = Tiers.filter {
            Index: Int -> CanPlay(Slots[Index].item) || ShortOnLevels(Slots[Index].item);
        }.maxByOrNull {
            Index: Int -> TierRank(Slots[Index].item, Index);
        };
        val Best: Int? = Tiers.filter {
            Index: Int -> CanPlay(Slots[Index].item);
        }.maxByOrNull {
            Index: Int -> TierRank(Slots[Index].item, Index);
        };
        if (Top != null && Top != Best && CanBuyBottles()) {
            if (BudgetSaid != Budget.Value) Say("Buying bottles.");
            NeedBottles = true;
            BackToTable();
            return;
        }
        if (Top != null && Top != Best && Bottles.Value) {
            StopOnBudget(TooExpensive(Slots[Top].item));
            return;
        }
        if (Best != null) {
            TargetSeries = MaxSeries(Slots[Best].item);
            BottleClicked = false;
            ClickAndWait(Best);
            return;
        }
        val Short: Boolean = Slots.any {
            Entry: Slot -> IsEntry(Entry.item) && ShortOnLevels(Entry.item);
        };
        if (Short && CanBuyBottles()) {
            NeedBottles = true;
            BackToTable();
            return;
        }
        if (Short) {
            Done("Not enough levels.");
            return;
        }
        Log("No playable tier for " + Chosen + ", skipping it.");
        Chosen?.let(Played::add);
        BackToTable();
    }

    private fun TooExpensive(Stack: ItemStack): String {
        val Cost: String? = ExperimentMenu.Lore(Stack).firstNotNullOfOrNull {
            Line: String -> START_COST.find(Line)?.groupValues?.get(1);
        };
        val Reason: String = if (BuyingFailed) "" else " and the bottle budget is used";
        return ExperimentMenu.Name(Stack) + " needs " + (Cost ?: "more") + " levels" + Reason + ", so " + Chosen + " was not played.";
    }

    private fun Play(CanClick: Boolean, Now: Long) {
        val Solver: ExperimentSolver? = Active;
        if (Solver == null || !ExperimentMenu.Title().startsWith(Solver.Prefix)) {
            MarkPlayed();
            Move(Step.FINISHING);
            return;
        }
        when (Solver.Tick(CanClick)) {
            Result.CLICKED -> Schedule(Now);
            Result.FINISHED -> Move(Step.FINISHING);
            Result.WAITING -> {
            };
        }
    }

    private fun Finish(Now: Long) {
        if (ExperimentMenu.Title().startsWith(TABLE)) {
            MarkPlayed();
            Move(Step.CHOOSE_GAME);
            return;
        }
        if (ClickOver(Now)) return;
        if (ExperimentMenu.Screen() != null) {
            if (Now - StepSince > (if (Active == null) FINISH_WAIT else CLOSE_WAIT)) ExperimentMenu.Close();
            return;
        }
        MarkPlayed();
        Move(Step.OPEN_TABLE);
    }

    private fun BuyRenewal(Game: Minecraft, CanClick: Boolean, Now: Long) {
        val Title: String = ExperimentMenu.Title();
        if (RenewStep == 2) {
            if (Title.startsWith(TABLE) && Now - StepSince > SETTLE) Move(Step.CHOOSE_GAME);
            else if (Now - StepSince > RENEW_WAIT) {
                ExperimentMenu.Close();
                Move(Step.OPEN_TABLE);
            }
            return;
        }
        if (RenewStep == 0 && Title.isNotEmpty() && !Title.startsWith(TABLE)) {
            Stop(null);
            return;
        }
        if (!CanClick || Now - StepSince < SETTLE) return;
        if (Title.isNotEmpty() && !Title.startsWith(TABLE)) {
            ConfirmRenewal(Now);
            return;
        }
        if (!Title.startsWith(TABLE)) {
            if (TimedOut(Now)) Move(Step.OPEN_TABLE);
            return;
        }
        if (RenewStep == 1) {
            CheckRenewed(Now);
            return;
        }
        ClickRenew(Game, Now);
    }

    private fun ConfirmRenewal(Now: Long) {
        val Confirm: Int = ExperimentMenu.FindName("Confirm");
        if (Confirm == -1) {
            if (TimedOut(Now)) Done("No confirm button.");
            return;
        }
        ClickAndWait(Confirm);
        Renewed();
        RenewStep = 2;
        StepSince = Now;
    }

    private fun CheckRenewed(Now: Long) {
        val Button: Int = ExperimentMenu.FindName("Renew");
        val Counted: Boolean = Button != -1 && RenewedCount(ExperimentMenu.StackAt(Button)) > RenewedBefore;
        val Reset: Boolean = Now - StepSince > MILLIS && (Button == -1 || ExperimentMenu.FindLore("Click to play") != -1);
        if (RenewedSeen || Counted || Reset) {
            RenewedSeen = false;
            Renewed();
            Move(Step.CHOOSE_GAME);
            return;
        }
        if (TimedOut(Now)) Stop("Renew failed.");
    }

    private fun Renewed() {
        CountRenewal(maxOf(RenewalsUsed, RenewedBefore + 1));
        Played.clear();
        Played.addAll(GAMES.filterNot(::Wanted));
        Say("Renewed (" + RenewalsUsed + "/" + Renewals.Value + ").");
    }

    private fun ClickRenew(Game: Minecraft, Now: Long) {
        var Button: Int = ExperimentMenu.FindName("Renew");
        if (Button == -1) Button = ExperimentMenu.FindLore("renew", true);
        if (Button == -1) {
            Finished();
            return;
        }
        val Stack: ItemStack = ExperimentMenu.StackAt(Button);
        val Used: MatchResult? = RENEWED.find(ExperimentMenu.Lore(Stack).joinToString(" "));
        if (Used != null && Used.groupValues[1].toInt() >= Used.groupValues[2].toInt()) {
            Done("No renewals left.");
            return;
        }
        if (ExperimentMenu.LoreHas(Stack, "afford") || ExperimentMenu.LoreHas(Stack, "Not enough")) {
            CantAfford(Game, Stack);
            return;
        }
        RenewedBefore = RenewalsUsed;
        RenewedSeen = false;
        BottleClicked = false;
        ClickAndWait(Button);
        RenewStep = 1;
        StepSince = Now;
    }

    private fun CantAfford(Game: Minecraft, Stack: ItemStack) {
        val Levels: Int = CostOf(Stack, "XP Levels");
        val Have: Int = Game.player?.experienceLevel ?: 0;
        if (Levels > 0 && Have < Levels && CanBuyBottles()) {
            if (BudgetSaid != Budget.Value) Say("Need " + Levels + " levels, buying bottles.");
            LevelGoal = Levels;
            NeedBottles = true;
            Move(Step.CHOOSE_GAME);
            return;
        }
        if (Levels > 0 && Have < Levels && Bottles.Value) {
            StopOnBudget("Can't afford renew, it needs " + Levels + " levels.");
            return;
        }
        val Bits: Int = CostOf(Stack, "Bits");
        Done("Can't afford renew" + (if (Bits > 0) " (" + Bits + " bits)." else "."));
    }

    private fun BuyBottles(Game: Minecraft, CanClick: Boolean, Now: Long) {
        val Player: LocalPlayer = Game.player ?: return;
        if (ExperimentMenu.Title().isEmpty()) {
            if (TimedOut(Now)) Move(Step.OPEN_TABLE);
            return;
        }
        if (!BottleClicked && ExperimentMenu.FindName("Experience Bottles") != -1) {
            if (TimedOut(Now)) Done("Bottle menu didn't open.");
            return;
        }
        if (!CanClick || Now - StepSince < SETTLE) return;
        if (BottleClicked) {
            CheckBottle(Player, Now);
            return;
        }
        if (Purchases >= BOTTLE_LIMIT) {
            StopBuying("Bottle limit hit.");
            return;
        }
        PickBottle(Player, Now);
    }

    private fun CheckBottle(Player: LocalPlayer, Now: Long) {
        val Applied: Boolean = Player.experienceLevel > LevelBeforeBuy;
        if (!Applied && Now - LastBuyAt < LEVEL_WAIT) return;
        BottleClicked = false;
        if (!Applied) {
            NeedBottles = false;
            Done("Bottle did nothing.");
            return;
        }
        if (Player.experienceLevel < LevelGoal && CoinsSpent < BudgetCoins()) return;
        NeedBottles = false;
        LevelGoal = 0;
        BackToTable();
    }

    private fun PickBottle(Player: LocalPlayer, Now: Long) {
        val Slots: List<Slot> = ExperimentMenu.Slots();
        val Owned: Int = Slots.indexOfFirst {
            Entry: Slot -> IsEntry(Entry.item) && ExperimentMenu.LoreHas(Entry.item, "consume") && ParseCoins(Entry.item) < 0L;
        };
        if (Owned != -1) {
            Purchases++;
            ClickBottle(Player, Owned, Now, 0L);
            return;
        }
        val Titanic: Int = Slots.indexOfFirst {
            Entry: Slot -> ExperimentMenu.Name(Entry.item).contains(TITANIC) && ParseCoins(Entry.item) >= 0L;
        };
        if (Titanic == -1) {
            if (TimedOut(Now)) StopBuying("No Titanic bottle to buy.");
            return;
        }
        val Price: Long = ParseCoins(Slots[Titanic].item);
        if (CoinsSpent + Price > BudgetCoins()) {
            Log("Bottle budget used.");
            LeaveBottles();
            return;
        }
        Purchases++;
        ClickBottle(Player, Titanic, Now, Price);
    }

    private fun CanBuyBottles(): Boolean {
        return Bottles.Value && (BottleClicked || (!BudgetUsed && CoinsSpent < BudgetCoins()));
    }

    private fun StopBuying(Why: String) {
        Say(Why);
        BuyingFailed = true;
        LeaveBottles();
    }

    private fun StopOnBudget(Why: String) {
        if (BuyingFailed) return Done(Why);
        val Said: Boolean = BudgetSaid == Budget.Value;
        BudgetSaid = Budget.Value;
        Done(if (Said) null else Why);
    }

    private fun LeaveBottles() {
        BudgetUsed = true;
        NeedBottles = false;
        LevelGoal = 0;
        BackToTable();
    }

    private fun ClickBottle(Player: LocalPlayer, Slot: Int, Now: Long, Price: Long) {
        val Name: String = ExperimentMenu.Name(ExperimentMenu.StackAt(Slot));
        LevelBeforeBuy = Player.experienceLevel;
        ClickAndWait(Slot);
        CoinsSpent += Price;
        if (Price > 0L) UseDay();
        Worked = true;
        BottleClicked = true;
        LastBuyAt = Now;
        Say(if (Price > 0L) "Bought " + Short(Name) + " (" + Coins(Price) + ")." else "Used " + Short(Name) + ".");
    }

    private fun Short(Name: String): String {
        return if (Name == BOTTLE) "XP Bottle" else Name.removeSuffix(" " + BOTTLE);
    }

    private fun Coins(Amount: Long): String {
        if (Amount >= MILLION) return String.format("%.1fM", Amount / MILLION.toDouble());
        if (Amount >= THOUSAND) return String.format("%.1fk", Amount / THOUSAND.toDouble());
        return Amount.toString();
    }

    private fun BudgetCoins(): Long {
        return Budget.Value * MILLION;
    }

    private fun BackToTable() {
        val Back: Int = ExperimentMenu.FindName("Go Back");
        if (Back != -1) {
            ClickAndWait(Back);
            Move(Step.CHOOSE_GAME);
            return;
        }
        ExperimentMenu.Close();
        Move(Step.OPEN_TABLE);
    }

    private fun SkipCooldown() {
        Log(Chosen + " is on cooldown, skipping it.");
        MarkPlayed();
        if (ExperimentMenu.Title().startsWith(TABLE)) Move(Step.CHOOSE_GAME);
        else BackToTable();
    }

    private fun MarkPlayed() {
        Chosen?.let(Played::add);
        Chosen = null;
        Active = null;
    }

    private fun IsEntry(Stack: ItemStack): Boolean {
        if (ExperimentMenu.IsFiller(Stack) || Stack.`is`(Items.ARROW) || Stack.`is`(Items.BARRIER)) return false;
        val Name: String = ExperimentMenu.Name(Stack);
        if (Name == "Close" || Name == "Go Back" || Name == "Experience Bottles") return false;
        return ExperimentMenu.Lore(Stack).isNotEmpty();
    }

    private fun IsPlayable(Stack: ItemStack): Boolean {
        val Lore: List<String> = ExperimentMenu.Lore(Stack);
        val Waiting: Boolean = Lore.any {
            Line: String -> Line.contains("cooldown", true) || Line.contains("practice", true);
        };
        return !Waiting && BLOCKERS.none {
            Word: String -> ExperimentMenu.LoreHas(Stack, Word);
        };
    }

    private fun ShortOnLevels(Stack: ItemStack): Boolean {
        return ExperimentMenu.Lore(Stack).any {
            Line: String ->
            val Lower: String = Line.lowercase();
            !Lower.contains("enchanting") && (Lower.contains("not enough") || Lower.contains("missing") || Lower.contains("need") || Lower.contains("too low")) && (Lower.contains("level") || Lower.contains("experience"));
        };
    }

    private fun ParseCoins(Stack: ItemStack): Long {
        ExperimentMenu.Lore(Stack).forEach {
            Line: String ->
            val Match: MatchResult = COINS.find(Line) ?: return@forEach;
            val Amount: Double = Match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return@forEach;
            return Math.ceil(Amount * Multiplier(Match.groupValues[2])).toLong();
        };
        return -1L;
    }

    private fun Multiplier(Suffix: String): Double {
        return when (Suffix.lowercase()) {
            "k" -> 1_000.0;
            "m" -> 1_000_000.0;
            "b" -> 1_000_000_000.0;
            else -> 1.0;
        };
    }

    private fun RenewedCount(Stack: ItemStack): Int {
        return RENEWED_COUNT.find(ExperimentMenu.Lore(Stack).joinToString(" "))?.groupValues?.get(1)?.toIntOrNull() ?: -1;
    }

    private fun CostOf(Stack: ItemStack, Label: String): Int {
        val Pattern: Regex = Regex("([\\d,]+)\\s*" + Regex.escape(Label));
        ExperimentMenu.Lore(Stack).forEach {
            Line: String ->
            val Match: MatchResult = Pattern.find(Line) ?: return@forEach;
            return Match.groupValues[1].replace(",", "").toIntOrNull() ?: -1;
        };
        return -1;
    }

    private fun Closed(): Boolean {
        return StopOnClose.Value && ExperimentMenu.Screen() == null && System.currentTimeMillis() - NextClickAt > MILLIS;
    }

    private fun ClickAndWait(Slot: Int) {
        ExperimentMenu.Click(Slot);
        Schedule(System.currentTimeMillis());
    }

    private fun Schedule(Now: Long) {
        NextClickAt = Now + ClickDelay.Value;
    }

    private fun Move(Next: Step) {
        JiggleClient.LOGGER.info("Auto Experiments: {} -> {} (menu \"{}\")", Current, Next, ExperimentMenu.Title());
        if (Next == Step.RENEWING) RenewStep = 0;
        Current = Next;
        StepSince = System.currentTimeMillis();
        TierLook = "";
        AskedToLook = false;
    }

    private fun TimedOut(Now: Long): Boolean {
        return Now - StepSince > TIMEOUT;
    }

    private fun Say(Text: String) {
        Log(Text);
        ChatUtil.Send(Text);
    }

    private fun Log(Text: String) {
        JiggleClient.LOGGER.info(PREFIX + Text);
    }
}
