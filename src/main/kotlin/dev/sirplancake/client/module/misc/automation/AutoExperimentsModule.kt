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
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.HypixelUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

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
    private const val REWARDS: String = "Rewards";
    private const val TIMEOUT: Long = 5000L;
    private const val SETTLE: Long = 400L;
    private const val OVER_WAIT: Long = 1500L;
    private const val CLOSE_WAIT: Long = 500L;
    private const val REOPEN_DELAY: Long = 600L;
    private const val REOPEN_RETRY: Long = 2000L;
    private const val REOPEN_LIMIT: Int = 5;
    private const val WAIT_NOTICE: Long = 4000L;
    private const val FINISH_WAIT: Long = 3000L;
    private const val BUY_WAIT: Long = 1000L;
    private const val RENEW_WAIT: Long = 1500L;
    private const val BOTTLE_LIMIT: Int = 20;
    private const val OVER_SLOT: Int = 11;
    private const val MILLION: Long = 1_000_000L;
    private const val MILLIS: Long = 1000L;
    private const val TIER_WEIGHT: Int = 1000;
    private val SERIES: Regex = Regex("Series of (\\d+)");
    private val TIERS: List<String> = listOf("Beginner", "High", "Grand", "Supreme", "Transcendent", "Metaphysical");
    private val GAMES: List<String> = listOf("Chronomatron", "Ultrasequencer", "Superpairs");
    private val BLOCKERS: List<String> = listOf("Already", "Locked", "Come back", "Not enough");
    private val COINS: Regex = Regex("([\\d,]+(?:\\.\\d+)?)\\s*([kKmMbB])?\\s*[Cc]oins");
    private val RENEWED: Regex = Regex("renewed (\\d+)/(\\d+)");
    private val RENEWED_COUNT: Regex = Regex("renewed (\\d+)/");

    override val ID: String = "auto_experiments";
    override val Name: String = "Auto Experiments";
    override val Description: String = "Plays Chronomatron, Ultrasequencer and Superpairs at the Experimentation Table, then renews and buys bottles if you let it.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Automation";
    override var Enabled: Boolean = false;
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
    private val Reopen: BooleanSetting = BooleanSetting("reopen", true);
    private val StopOnClose: BooleanSetting = BooleanSetting("stop_on_close", true);
    private val CloseWhenDone: BooleanSetting = BooleanSetting("close_when_done", true);
    override val Stored: List<Setting<*>> = listOf(Chronomatron, Ultrasequencer, Superpairs, MaximizeXP, Serums, ChronomatronRound, UltrasequencerRound, AvoidXP, ClickDelay, Renew, Renewals, Bottles, Budget, Reopen, StopOnClose, CloseWhenDone);

    private val Solvers: List<ExperimentSolver> = listOf(SequenceSolver(SequenceSolver.Kind.CHRONOMATRON), SequenceSolver(SequenceSolver.Kind.ULTRASEQUENCER), SuperpairsSolver());
    private val Played: MutableSet<String> = linkedSetOf();
    private var Current: Step = Step.IDLE;
    private var Active: ExperimentSolver? = null;
    private var Chosen: String? = null;
    private var StepSince: Long = 0L;
    private var NextClickAt: Long = 0L;
    private var TableWasOpen: Boolean = false;
    private var Worked: Boolean = false;
    private var Notified: Boolean = false;
    internal var TargetSeries: Int = 0
        private set;
    private var RenewalsBought: Int = 0;
    private var RenewStep: Int = 0;
    private var RenewedBefore: Int = -1;
    private var NeedBottles: Boolean = false;
    private var BottleClicked: Boolean = false;
    private var LastBuyAt: Long = 0L;
    private var LevelBeforeBuy: Int = 0;
    private var CoinsSpent: Long = 0L;
    private var Purchases: Int = 0;
    private var ReopenedAt: Long = 0L;
    private var ReopenTries: Int = 0;
    private var OverClickedAt: Long = 0L;
    private var OverSince: Long = 0L;
    private var CooldownSeen: Boolean = false;
    private var RenewedSeen: Boolean = false;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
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
            Switch("Reopen Table", Reopen),
            Switch("Stop When Closed", StopOnClose),
            Switch("Close When Done", CloseWhenDone)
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

    private fun Hear(Text: String) {
        if (Text.contains("You bought a bonus charge for the Experimentation Table")) RenewedSeen = true;
        if (Text.contains("This experiment is on cooldown") || Text.contains("only play practice mode")) CooldownSeen = true;
    }

    private fun Tick(Game: Minecraft) {
        if (Game.player == null || Game.level == null) return;
        val Now: Long = System.currentTimeMillis();
        val TableOpen: Boolean = ExperimentMenu.Title().startsWith(TABLE);
        val JustOpened: Boolean = TableOpen && !TableWasOpen;
        TableWasOpen = TableOpen;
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
        RenewalsBought = 0;
        NeedBottles = false;
        BottleClicked = false;
        CoinsSpent = 0L;
        Purchases = 0;
        ReopenTries = 0;
        Notified = false;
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
        Done(if (Worked) "All experiments done." else null);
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
            ReopenTries = 0;
            Notified = false;
            Move(Step.CHOOSE_GAME);
            return;
        }
        if (ClickOver(Now) || ExperimentMenu.Screen() != null) return;
        if (Reopen.Value && Now - StepSince > REOPEN_DELAY && Now - ReopenedAt > REOPEN_RETRY && ReopenTries < REOPEN_LIMIT && TryReopen(Game)) {
            ReopenedAt = Now;
            ReopenTries++;
            return;
        }
        if (Now - StepSince > WAIT_NOTICE && !Notified) {
            Say("Look at the Experimentation Table to carry on.");
            Notified = true;
        }
    }

    private fun TryReopen(Game: Minecraft): Boolean {
        val Hit: BlockHitResult = Game.hitResult as? BlockHitResult ?: return false;
        val Level: ClientLevel = Game.level ?: return false;
        if (Hit.type != HitResult.Type.BLOCK || !Level.getBlockState(Hit.blockPos).`is`(Blocks.ENCHANTING_TABLE)) return false;
        KeyMapping.click(KeyMappingHelper.getBoundKeyOf(Game.options.keyUse));
        return true;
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
        return Title.startsWith(OVER) || Title.endsWith(REWARDS);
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
            if (Closed()) Stop("Menu closed, stopped.");
            else if (TimedOut(Now)) Move(Step.OPEN_TABLE);
            return;
        }
        if (!CanClick || Now - StepSince < SETTLE) return;
        if (NeedBottles) {
            OpenBottles();
            return;
        }
        GAMES.forEach {
            Game: String ->
            if (Game !in Played && TryGame(Game)) return;
        };
        if (Renew.Value && RenewalsBought < Renewals.Value) {
            Move(Step.RENEWING);
            return;
        }
        Finished();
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
            Done("Couldn't find the Experience Bottles button.");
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
            Say("Playing " + Title + ".");
            Move(Step.PLAYING);
            return;
        }
        if (Title.isEmpty() && Closed()) {
            Stop("Menu closed, stopped.");
            return;
        }
        if (Title.startsWith(TABLE) || Title.isEmpty()) {
            if (TimedOut(Now)) Move(Step.OPEN_TABLE);
            return;
        }
        if (!CanClick) return;
        val Slots: List<Slot> = ExperimentMenu.Slots();
        val Loaded: Boolean = Slots.any {
            Entry: Slot -> IsEntry(Entry.item);
        };
        if (Now - StepSince < SETTLE || !Loaded) {
            if (TimedOut(Now)) BackToTable();
            return;
        }
        PickTier(Slots);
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
        if (Top != null && Top != Best && Bottles.Value && CoinsSpent < BudgetCoins() && Purchases < BOTTLE_LIMIT) {
            Say("Getting Experience Bottles to play " + ExperimentMenu.Name(Slots[Top].item) + ".");
            NeedBottles = true;
            BackToTable();
            return;
        }
        if (Best != null) {
            TargetSeries = MaxSeries(Slots[Best].item);
            ClickAndWait(Best);
            return;
        }
        val Short: Boolean = Slots.any {
            Entry: Slot -> IsEntry(Entry.item) && ShortOnLevels(Entry.item);
        };
        if (Short && Bottles.Value) {
            NeedBottles = true;
            BackToTable();
            return;
        }
        if (Short) {
            Done("Not enough levels for " + Chosen + ", and bottle buying is off.");
            return;
        }
        Log("No playable tier for " + Chosen + ", skipping it.");
        Chosen?.let(Played::add);
        BackToTable();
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
            if (TimedOut(Now)) Done("Couldn't find the renewal Confirm button.");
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
        if (TimedOut(Now)) Stop("Renewing didn't do anything. Stopped so it doesn't spend bits twice.");
    }

    private fun Renewed() {
        RenewalsBought++;
        Played.clear();
        Played.addAll(GAMES.filterNot(::Wanted));
        Say("Renewed experiments (" + RenewalsBought + "/" + Renewals.Value + ").");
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
            Done("You've used all " + Used.groupValues[2] + " renewals for today.");
            return;
        }
        if (ExperimentMenu.LoreHas(Stack, "afford") || ExperimentMenu.LoreHas(Stack, "Not enough")) {
            CantAfford(Game, Stack);
            return;
        }
        RenewedBefore = RenewedCount(Stack);
        RenewedSeen = false;
        ClickAndWait(Button);
        RenewStep = 1;
        StepSince = Now;
    }

    private fun CantAfford(Game: Minecraft, Stack: ItemStack) {
        val Levels: Int = CostOf(Stack, "XP Levels");
        val Have: Int = Game.player?.experienceLevel ?: 0;
        if (Levels > 0 && Have < Levels && Bottles.Value && CoinsSpent < BudgetCoins()) {
            Say("Renewing needs " + Levels + " levels, you have " + Have + ". Getting bottles first.");
            NeedBottles = true;
            Move(Step.CHOOSE_GAME);
            return;
        }
        val Bits: Int = CostOf(Stack, "Bits");
        Done("Can't afford to renew" + (if (Bits > 0) " (" + Bits + " bits)." else "."));
    }

    private fun BuyBottles(Game: Minecraft, CanClick: Boolean, Now: Long) {
        val Player: LocalPlayer = Game.player ?: return;
        if (ExperimentMenu.Title().isEmpty()) {
            if (TimedOut(Now)) Move(Step.OPEN_TABLE);
            return;
        }
        if (!BottleClicked && ExperimentMenu.FindName("Experience Bottles") != -1) {
            if (TimedOut(Now)) Done("The Experience Bottles menu didn't open.");
            return;
        }
        if (!CanClick || Now - StepSince < SETTLE) return;
        if (BottleClicked) {
            CheckBottle(Player, Now);
            return;
        }
        if (++Purchases > BOTTLE_LIMIT) {
            Done("Bought bottles " + BOTTLE_LIMIT + " times and still short on levels.");
            return;
        }
        PickBottle(Player, Now);
    }

    private fun CheckBottle(Player: LocalPlayer, Now: Long) {
        if (Now - LastBuyAt < BUY_WAIT) return;
        BottleClicked = false;
        NeedBottles = false;
        if (Player.experienceLevel <= LevelBeforeBuy) {
            Done("Bottles didn't raise your level. Stopped to protect your coins.");
            return;
        }
        BackToTable();
    }

    private fun PickBottle(Player: LocalPlayer, Now: Long) {
        val Slots: List<Slot> = ExperimentMenu.Slots();
        val Owned: Int = Slots.indexOfFirst {
            Entry: Slot -> IsEntry(Entry.item) && ExperimentMenu.LoreHas(Entry.item, "consume") && ParseCoins(Entry.item) < 0L;
        };
        if (Owned != -1) {
            ClickBottle(Player, Owned, Now, 0L);
            return;
        }
        val Best: Int = Slots.indices.filter {
            Index: Int -> BottleRank(Slots[Index].item) > 0 && ParseCoins(Slots[Index].item) >= 0L && CoinsSpent + ParseCoins(Slots[Index].item) <= BudgetCoins();
        }.maxWithOrNull(compareBy({
            Index: Int -> BottleRank(Slots[Index].item);
        }, {
            Index: Int -> -ParseCoins(Slots[Index].item);
        })) ?: -1;
        if (Best == -1) {
            Done("No Experience Bottle fits the budget (" + (BudgetCoins() - CoinsSpent) + " coins left).");
            return;
        }
        ClickBottle(Player, Best, Now, ParseCoins(Slots[Best].item));
    }

    private fun BottleRank(Stack: ItemStack): Int {
        if (!IsEntry(Stack)) return 0;
        val Name: String = ExperimentMenu.Name(Stack);
        if (Name.contains("Titanic")) return 3;
        if (Name.contains("Grand")) return 2;
        return if (Name.contains("Experience")) 1 else 0;
    }

    private fun ClickBottle(Player: LocalPlayer, Slot: Int, Now: Long, Price: Long) {
        val Name: String = ExperimentMenu.Name(ExperimentMenu.StackAt(Slot));
        LevelBeforeBuy = Player.experienceLevel;
        ClickAndWait(Slot);
        CoinsSpent += Price;
        Worked = true;
        BottleClicked = true;
        LastBuyAt = Now;
        Say(if (Price > 0L) "Bought " + Name + " for " + Price + " coins." else "Used " + Name + " from your inventory.");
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
            (Lower.contains("not enough") || Lower.contains("missing") || Lower.contains("need") || Lower.contains("too low")) && (Lower.contains("level") || Lower.contains("experience"));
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
