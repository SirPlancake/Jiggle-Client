package dev.sirplancake.client.module.misc.automation;

import dev.sirplancake.client.JiggleClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import kotlin.math.abs;
import kotlin.math.ceil;

class MuseumSession(val Book: MuseumBook, val Prices: Map<String, Double>, val Donated: Set<String>, val Owned: Set<String>, Held: Map<String, Int>, val Target: Int, val Limit: Double, val Priority: MuseumPriority, Plain: Set<String>, val ProfileID: String) {
    companion object {
        private const val PLANNED_SHARE: Double = 0.95;
    }

    val Stock: MutableMap<String, Int> = Held.toMutableMap();
    val Ready: MutableSet<String> = Plain.toMutableSet();
    val Blocked: MutableSet<String> = linkedSetOf();
    val Made: MutableSet<String> = linkedSetOf();
    val Gifts: MutableSet<String> = linkedSetOf();
    val Parts: MutableList<String> = mutableListOf();
    private val Consumed: MutableSet<String> = linkedSetOf();
    val Locked: MutableSet<String> = linkedSetOf();
    var Spent: Double = 0.0;

    fun Plan(): MuseumPlan {
        val Kept: Set<String> = Owned - Consumed - Parts.filter(::IsUsable).toSet();
        return MuseumPlanner(Book, Prices, Kept, Stock, Blocked, Priority, Ready).Plan(Donated + Made, Target, Left());
    }

    fun Left(): Double {
        return Limit * PLANNED_SHARE - Spent;
    }

    private fun IsUsable(ID: String): Boolean {
        val Own: Int = Parts.count(ID::equals);
        return ID in Ready && (Stock[ID] ?: 0) in 1..Own;
    }

    fun AddParts(IDs: List<String>, Held: Map<String, Int>) {
        for (ID: String in IDs) {
            val Count: Int = maxOf(Stock[ID] ?: 0, Held[ID] ?: 0);
            if (Count == 0) continue;
            Stock[ID] = Count;
            Parts.add(ID);
        }
    }

    fun Change(ID: String, Count: Int) {
        Stock[ID] = ((Stock[ID] ?: 0) + Count).coerceAtLeast(0);
    }

    fun Crafted(ID: String, Reserved: Boolean) {
        val Recipe: MuseumRecipe = Book.Recipe(ID) ?: return;
        Recipe.Parts.forEach {
            (Part: String, Count: Int) ->
            Change(Part, -Count);
            if (UsePart(Part, Count) && Stock[Part] == 0) {
                Consumed.add(Part);
                Ready.remove(Part);
            }
        };
        if (Reserved) return;
        Change(ID, Recipe.Makes);
        if (ID !in Prices && !Book.IsMaterial(ID)) repeat(Recipe.Makes) {
            _: Int -> Parts.add(ID);
        };
    }

    private fun UsePart(ID: String, Count: Int): Boolean {
        val Known: Boolean = ID in Parts;
        repeat(Count) {
            _: Int -> Parts.remove(ID);
        };
        return Known;
    }
}

class MuseumRunner(private val Session: MuseumSession, private val Delay: Long, private val OnMade: (String) -> Unit, private val OnEnd: (String) -> Unit, private val OnDearer: (Double) -> Unit) {
    companion object {
        private const val RECIPE_COMMAND: String = "viewrecipe ";
        private const val BAZAAR_COMMAND: String = "bz ";
        private const val SUPERCRAFT: String = "Supercraft";
        private const val BAZAAR: String = "Bazaar";
        private const val CONFIRM: String = "Confirm Instant Buy";
        private const val WARNING: String = "Confirm";
        private const val READY: String = "Click to confirm";
        private const val EXECUTING: String = "[Bazaar] Executing instant buy";
        private const val NOT_UNLOCKED: String = "You haven't unlocked this recipe!";
        private const val TOO_POOR: String = "You cannot afford this!";
        private const val MAX_FAILURES: Int = 4;
        private val REFUSED: List<String> = listOf("[Bazaar] Couldn't match the quoted price", "[Bazaar] Couldn't find any sellers");
        private val REFUND: Regex = Regex("^Escrow refunded ([\\d,.]+) coins for Bazaar Instant Buy Submit!");
        private const val REFUND_SLACK: Double = 0.01;
        private const val BUY_BUTTON: String = "Buy Instantly";
        private const val CUSTOM: String = "Custom Amount";
        private const val MENU_TIMEOUT: Long = 5000L;
        private const val BUY_TIMEOUT: Long = 20000L;
        private const val ANSWER_TIMEOUT: Long = 15000L;
        private const val LOAD_WAIT: Long = 500L;
        private const val RECHECK_WAIT: Long = 1500L;
        private const val RETRY_WAIT: Long = 3000L;
        private const val STACK: Int = 64;
        private const val FREE_SLOTS: Int = 5;
        private const val MAX_RECHECKS: Int = 3;
        private const val MAX_BAD_STARTS: Int = 8;
        private const val DEARER: Double = 1.1;
        private const val PRICE_JUMP: Double = 1.5;
        private const val PRICE_SLACK: Double = 5000.0;
        private const val MAX_MARKUP: Double = 3.0;
        private const val CHEAP: Double = 50000.0;
        private val MARKUP: Regex = Regex("paying x([\\d,.]+)", RegexOption.IGNORE_CASE);
        private val LOCKED: Regex = Regex("\\b(locked|not unlocked|haven't unlocked|requires)\\b", RegexOption.IGNORE_CASE);
        private val RESOURCE: Regex = Regex("([\\d,]+)/([\\d,]+) (?:\\([\\d,]+x\\) )?(.+)");
        private val PRICE: Regex = Regex("(?:Price|Total|Cost): ([\\d,.]+) coins", RegexOption.IGNORE_CASE);
        private val AMOUNT: Regex = Regex("Amount: ([\\d,]+)", RegexOption.IGNORE_CASE);
        private val BOUGHT: Regex = Regex("^\\[Bazaar] Bought ([\\d,]+)x (.+) for ([\\d,.]+) coins");
        val CRAFTED: Regex = Regex("^(?:§.|\\s)*You Supercrafted (.+?)(?: ?x[\\d,]+)?!");
    }

    private enum class Phase {
        CHECKING,
        CRAFTING,
        BUYING
    }

    private class Need(val Part: String, val Name: String, val Count: Int);

    private class Offer(val Slot: Int, val Price: Double, val Amount: Int);

    private var Goals: ArrayDeque<MuseumGoal> = ArrayDeque();
    private var Current: MuseumGoal? = null;
    private var FoundPiece: Boolean = false;
    private var Steps: List<Pair<String, Int>> = listOf();
    private var Index: Int = 0;
    private var Finished: Int = 0;
    private var State: Phase = Phase.CHECKING;
    private var Asked: Boolean = false;
    private var OldMenu: Int = -1;
    private var MenuSeenAt: Long = 0L;
    private var StepSince: Long = 0L;
    private var NextAt: Long = 0L;
    private var ClickedAt: Long = 0L;
    private var ClickedMenu: Int = -1;
    private var MenuClickedAt: Long = 0L;
    private var Buying: Need? = null;
    private var SignDone: Boolean = false;
    private var Answered: Boolean = false;
    private var Executing: Boolean = false;
    private var Unavailable: Boolean = false;
    private var Refused: Boolean = false;
    private var Failures: Int = 0;
    private var WarnedMenu: Int = -1;
    private var Approved: Boolean = false;
    private var Quote: Double = 0.0;
    private var Unconfirmed: Need? = null;
    private var Rechecks: Int = 0;
    private val Bought: MutableSet<String> = linkedSetOf();
    private var Passed: Int = 0;
    private var Skips: Int = 0;
    private var Announced: Double = 0.0;
    var Full: Boolean = false
        private set;
    var Running: Boolean = true
        private set;

    fun Start(Plan: MuseumPlan) {
        Goals = ArrayDeque(Plan.Goals);
        Announced = Session.Spent + Plan.Cost;
        NextGoal();
    }

    fun Stop(Why: String) {
        if (!Running) return;
        Running = false;
        Log("ended: " + Why + " (menu \"" + ExperimentMenu.Title() + "\")");
        OnEnd(Why);
    }

    fun Hear(Text: String) {
        if (!Running) return;
        if (Text.startsWith(NOT_UNLOCKED) && Asked && State != Phase.BUYING) Unavailable = true;
        if (Unconfirmed != null && HearPurchase(Text, Unconfirmed)) {
            Unconfirmed = null;
            Rechecks = 0;
        }
        if (ClickedAt == 0L) return;
        if (State == Phase.CRAFTING) {
            val Found: MatchResult = CRAFTED.find(Text) ?: return;
            if (Found.groupValues[1].trim() == Session.Book.ItemName(Steps[Index].first)) Answered = true;
            return;
        }
        if (Text.startsWith(TOO_POOR)) return Stop("Stopped, you don't have enough coins for " + Buying?.Name + ".");
        if (Text.startsWith(EXECUTING)) Executing = true;
        if (IsRefusal(Text)) Refused = true;
        if (State == Phase.BUYING && HearPurchase(Text, Buying)) Answered = true;
    }

    private fun IsRefusal(Text: String): Boolean {
        if (REFUSED.any(Text::startsWith)) return true;
        val Refund: Double = Number(REFUND.find(Text)?.groupValues?.get(1) ?: return false);
        return abs(Refund - Quote) <= 1.0 + Quote * REFUND_SLACK;
    }

    private fun HearPurchase(Text: String, Order: Need?): Boolean {
        val Found: MatchResult = BOUGHT.find(Text) ?: return false;
        if (Order == null || Found.groupValues[2].trim() != Order.Name) return false;
        Session.Spent += Number(Found.groupValues[3]);
        Session.Change(Order.Part, Number(Found.groupValues[1]).toInt());
        return true;
    }

    fun Tick(Game: Minecraft) {
        val Now: Long = System.currentTimeMillis();
        if (!Running || Now < NextAt) return;
        NextAt = Now + Delay;
        if (State == Phase.BUYING) Buy(Game, Now) else Recipe(Game, Now);
    }

    private fun NextGoal() {
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return Stop("Stopped.");
        val Goal: MuseumGoal = Goals.removeFirstOrNull() ?: return Stop("Done.");
        if (Free(Player) < FREE_SLOTS) {
            Full = true;
            return Stop("Your inventory is nearly full.");
        }
        if (Goal.Cost > Session.Left()) return FitLimit();
        Announce(Goal);
        Current = Goal;
        FoundPiece = false;
        Steps = Goal.Crafts.toList();
        Log("next is " + Goal.Name + ", " + Steps + ", about " + Goal.Cost.toLong() + " coins");
        Move(Phase.CHECKING, 0);
    }

    private fun Announce(Next: MuseumGoal) {
        val Expected: Double = Session.Spent + Next.Cost + Goals.sumOf(MuseumGoal::Cost);
        if (Expected <= Announced * DEARER) return;
        Announced = Expected;
        OnDearer(Expected);
    }

    private fun Move(Next: Phase, Step: Int) {
        State = Next;
        Index = Step;
        Finished = 0;
        Bought.clear();
        Reopen();
    }

    private fun Reopen() {
        Asked = false;
        Answered = false;
        SignDone = false;
        Executing = false;
        Refused = false;
        Unavailable = false;
        WarnedMenu = -1;
        Approved = false;
        ClickedAt = 0L;
        ClickedMenu = -1;
        MenuSeenAt = 0L;
    }

    private fun Ask(Player: LocalPlayer, Command: String, Now: Long) {
        OldMenu = Menu();
        Asked = true;
        StepSince = Now;
        Player.connection.sendCommand(Command);
    }

    private fun Skip(Why: String) {
        val Blocked: String = Steps[Index].first;
        Log("skipped " + Current?.Name + " at " + Blocked + ": " + Why);
        Session.Blocked.add(Blocked);
        Skips++;
        if (Passed == 0 && Skips >= MAX_BAD_STARTS) return Stop("Stopped, " + Skips + " recipes in a row wouldn't open. The last problem was: " + Why + ".");
        Replan();
    }

    private fun SkipLocked() {
        val Recipe: String = Steps[Index].first;
        Log("skipped " + Current?.Name + ", you haven't unlocked " + Recipe);
        Session.Blocked.add(Recipe);
        Session.Locked.add(Recipe);
        Replan();
    }

    private fun StopUnconfirmed(Name: String) {
        Stop("Stopped, the Bazaar didn't confirm buying " + Name + ".");
    }

    private fun Replan() {
        val Order: Need? = Unconfirmed;
        if (Order != null) return StopUnconfirmed(Order.Name);
        Goals = ArrayDeque(Session.Plan().Goals);
        NextGoal();
    }

    private fun FitLimit() {
        Goals = ArrayDeque(Session.Plan().Goals);
        if (Goals.isEmpty()) return Stop("Stopped, the other items would go over your coin limit.");
        NextGoal();
    }

    private fun Recipe(Game: Minecraft, Now: Long) {
        val Player: LocalPlayer = Game.player ?: return Stop("Stopped.");
        val ID: String = Steps[Index].first;
        if (ClickedAt != 0L) return AwaitCraft(Now);
        if (!Asked && State == Phase.CRAFTING && Unconfirmed == null && IsPiece(ID) && Holds(Player, ID)) {
            Log("already holding " + ID + ", not crafting it again");
            FoundPiece = true;
            return StepDone();
        }
        if (!Asked) return Ask(Player, RECIPE_COMMAND + ID, Now);
        if (Unavailable) return SkipLocked();
        if (Menu() == -1 || Menu() == OldMenu) {
            if (Now - StepSince > MENU_TIMEOUT) Skip("the recipe didn't open");
            return;
        }
        if (MenuSeenAt == 0L) MenuSeenAt = Now;
        if (Now - MenuSeenAt < LOAD_WAIT) return;
        val Button: Int = ExperimentMenu.FindName(SUPERCRAFT);
        if (Button < 0) return Skip("it has no Supercraft button");
        val Lore: List<String> = ExperimentMenu.Lore(ExperimentMenu.StackAt(Button));
        if (Lore.any(LOCKED::containsMatchIn)) return SkipLocked();
        if (State == Phase.CHECKING) return Checked(Lore);
        Craft(Player, Button, Lore, Now);
    }

    private fun Checked(Lore: List<String>) {
        Passed++;
        val Believed: Map<String, Int> = Session.Stock.toMap();
        val Resources: List<MatchResult> = Lore.mapNotNull(RESOURCE::find);
        CountStock(Resources);
        val Lost: MatchResult? = Resources.firstOrNull {
            Line: MatchResult -> IsShort(Line) && !IsObtainable(Line);
        };
        if (Lost != null) {
            val Part: String? = PartOf(Lost);
            if (Part != null && (Believed[Part] ?: 0) > (Session.Stock[Part] ?: 0)) return Replan();
            return Skip(Lost.groupValues[3].trim() + " is missing and isn't on the Bazaar");
        }
        if (Index + 1 < Steps.size) return Move(Phase.CHECKING, Index + 1);
        Move(Phase.CRAFTING, 0);
    }

    private fun Craft(Player: LocalPlayer, Button: Int, Lore: List<String>, Now: Long) {
        val Resources: List<MatchResult> = Lore.mapNotNull(RESOURCE::find);
        if (Resources.isEmpty()) {
            Log("could not read materials from " + Lore);
            return Stop("Stopped, I couldn't read the materials in the recipe menu.");
        }
        CountStock(Resources);
        val Lacking: List<MatchResult> = Resources.filter(::IsShort);
        val Order: Need? = Unconfirmed;
        if (Order != null) {
            val Arrived: Boolean = Lacking.none {
                Line: MatchResult -> PartOf(Line) == Order.Part;
            };
            if (!Arrived) return Recheck(Order.Name, Now);
            Session.Spent += Quote;
            Unconfirmed = null;
        }
        val Short: MatchResult? = Lacking.firstOrNull {
            Line: MatchResult -> Session.Prices[PartOf(Line)] == null;
        } ?: Lacking.firstOrNull();
        if (Short != null) return Missing(Player, Short, Now);
        ClickedAt = Now;
        ExperimentMenu.Click(Button);
    }

    private fun CountStock(Resources: List<MatchResult>) {
        Resources.forEach {
            Line: MatchResult ->
            val Part: String? = PartOf(Line);
            if (Part != null) Session.Stock[Part] = Number(Line.groupValues[1]).toInt();
        };
    }

    private fun IsShort(Line: MatchResult): Boolean {
        return Number(Line.groupValues[1]) < Number(Line.groupValues[2]);
    }

    private fun IsObtainable(Line: MatchResult): Boolean {
        val Part: String = PartOf(Line) ?: return false;
        return Part in Session.Prices || Steps.any {
            (ID: String, _: Int) -> ID == Part;
        };
    }

    private fun PartOf(Line: MatchResult): String? {
        val Name: String = Line.groupValues[3].trim();
        return Session.Book.Recipe(Steps[Index].first)?.Parts?.keys?.firstOrNull {
            ID: String -> Session.Book.ItemName(ID) == Name;
        };
    }

    private fun Missing(Player: LocalPlayer, Line: MatchResult, Now: Long) {
        val Name: String = Line.groupValues[3].trim();
        val Count: Int = (Number(Line.groupValues[2]) - Number(Line.groupValues[1])).toInt();
        val Part: String = PartOf(Line) ?: return Skip("I don't know the material " + Name);
        if (Part in Bought) return Recheck(Name, Now);
        val Price: Double = Session.Prices[Part] ?: return Skip(Name + " is missing and isn't on the Bazaar");
        if (Session.Spent + Price * Count > Session.Limit) return Stop("Stopped, " + Name + " would go over your coin limit.");
        if (ceil(Count.toDouble() / STACK).toInt() > Free(Player) - 1) return Skip(Count.toString() + " " + Name + " won't fit in your inventory");
        Buying = Need(Part, Name, Count);
        Rechecks = 0;
        Failures = 0;
        State = Phase.BUYING;
        Reopen();
    }

    private fun Recheck(Name: String, Now: Long) {
        Rechecks++;
        if (Rechecks > MAX_RECHECKS && Unconfirmed != null) return StopUnconfirmed(Name);
        if (Rechecks > MAX_RECHECKS) return Stop("Stopped, I bought " + Name + " but the recipe still says it's missing.");
        Reopen();
        NextAt = Now + RECHECK_WAIT;
    }

    private fun AwaitCraft(Now: Long) {
        if (!Answered) {
            if (Now - ClickedAt > ANSWER_TIMEOUT) Stop("Stopped, Supercraft didn't answer.");
            return;
        }
        Finished++;
        Bought.clear();
        Session.Crafted(Steps[Index].first, IsPiece(Steps[Index].first));
        OnMade(Steps[Index].first);
        if (Finished < Steps[Index].second) return Reopen();
        StepDone();
    }

    private fun IsPiece(ID: String): Boolean {
        return ID in Session.Book.Pieces(Current?.ID ?: "");
    }

    private fun Holds(Player: LocalPlayer, ID: String): Boolean {
        return Player.inventory.any {
            Stack: ItemStack -> Stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getStringOr("id", "") == ID;
        };
    }

    private fun StepDone() {
        if (IsPiece(Steps[Index].first)) Session.Ready.add(Steps[Index].first);
        if (Index + 1 < Steps.size) return Move(Phase.CRAFTING, Index + 1);
        val Goal: MuseumGoal = Current ?: return Stop("Stopped.");
        Session.Made.add(Goal.ID);
        if (!FoundPiece) Session.Gifts.add(Goal.ID);
        OnMade(Goal.ID);
        NextGoal();
    }

    private fun Buy(Game: Minecraft, Now: Long) {
        val Player: LocalPlayer = Game.player ?: return Stop("Stopped.");
        val Order: Need = Buying ?: return Stop("Stopped.");
        if (ClickedAt != 0L) return AwaitPurchase(Order, Now);
        if (!Asked) return Ask(Player, BAZAAR_COMMAND + Order.Name, Now);
        if (Now - StepSince > BUY_TIMEOUT) return Stop("Stopped, I couldn't buy " + Order.Name + " from the Bazaar.");
        val Open: Screen? = Game.gui.screen();
        if (Open is AbstractSignEditScreen) return Type(Open, Order.Count);
        val Menu: Int = Menu();
        if (Menu == -1 || Menu == OldMenu) return;
        if (Menu == ClickedMenu && Now - MenuClickedAt < RETRY_WAIT) return;
        val Title: String = ExperimentMenu.Title();
        if (Title.startsWith(CONFIRM)) return Confirm(Order, Now);
        val Button: Int = Button(Title, Order.Name);
        if (Button < 0) return;
        ClickedMenu = Menu;
        MenuClickedAt = Now;
        ExperimentMenu.Click(Button);
    }

    private fun Button(Title: String, Name: String): Int {
        val Instant: Int = ExperimentMenu.FindName(BUY_BUTTON);
        if (Instant >= 0) return Instant;
        val Custom: Int = ExperimentMenu.FindName(CUSTOM);
        if (Custom >= 0) return Custom;
        if (!Title.startsWith(BAZAAR)) return -1;
        return ExperimentMenu.Slots().indexOfFirst {
            Entry: Slot -> ExperimentMenu.Name(Entry.item) == Name;
        };
    }

    private fun Type(Open: AbstractSignEditScreen, Count: Int) {
        if (SignDone) return;
        SignDone = true;
        Count.toString().forEach {
            Digit: Char -> Open.charTyped(CharacterEvent(Digit.code));
        };
        Open.onClose();
    }

    private fun Confirm(Order: Need, Now: Long) {
        val Found: Offer = ReadOffer() ?: return;
        if (!Accepts(Order, Found)) return;
        ClickedAt = Now;
        Quote = Found.Price;
        ExperimentMenu.Click(Found.Slot);
    }

    private fun Warning(Order: Need, Now: Long) {
        val Menu: Int = Menu();
        if (Executing || Approved || ExperimentMenu.Title() != WARNING) return;
        if (Menu != WarnedMenu) {
            WarnedMenu = Menu;
            ClickedAt = Now;
        }
        val Found: Offer = ReadOffer() ?: return;
        val Lore: List<String> = ExperimentMenu.Lore(ExperimentMenu.StackAt(Found.Slot));
        if (Lore.none(READY::equals)) return;
        if (!Accepts(Order, Found)) return;
        val Markup: Double = Lore.firstNotNullOfOrNull(MARKUP::find)?.let {
            Line: MatchResult -> Number(Line.groupValues[1]);
        } ?: 1.0;
        if (Markup > MAX_MARKUP && Found.Price > CHEAP) return Skip(Order.Name + " costs " + Markup + " times its usual price");
        Log("accepting the price warning for " + Order.Count + " " + Order.Name + ", " + Found.Price + " coins, x" + Markup);
        Approved = true;
        ClickedAt = Now;
        Quote = Found.Price;
        ExperimentMenu.Click(Found.Slot);
    }

    private fun Accepts(Order: Need, Found: Offer): Boolean {
        val Expected: Double = (Session.Prices[Order.Part] ?: 0.0) * Order.Count;
        if (Found.Amount != Order.Count) {
            Stop("Stopped, the Bazaar offered " + Found.Amount + " " + Order.Name + " instead of " + Order.Count + ".");
            return false;
        }
        if (Session.Spent + Found.Price > Session.Limit) {
            Stop("Stopped, " + Order.Name + " would go over your coin limit.");
            return false;
        }
        if (Found.Price > Expected * PRICE_JUMP + PRICE_SLACK) {
            Skip(Order.Name + " costs much more than expected");
            return false;
        }
        return true;
    }

    private fun ReadOffer(): Offer? {
        ExperimentMenu.Slots().forEachIndexed {
            Position: Int, Entry: Slot ->
            val Lore: List<String> = ExperimentMenu.Lore(Entry.item);
            val Price: MatchResult? = Lore.firstNotNullOfOrNull(PRICE::find);
            val Amount: MatchResult? = Lore.firstNotNullOfOrNull(AMOUNT::find);
            if (Price != null && Amount != null) return Offer(Position, Number(Price.groupValues[1]), Number(Amount.groupValues[1]).toInt());
        };
        return null;
    }

    private fun Retry(Order: Need, Now: Long) {
        Failures++;
        Log("the Bazaar refused " + Order.Count + " " + Order.Name + ", failure " + Failures);
        if (Failures >= MAX_FAILURES) return Skip("the price of " + Order.Name + " keeps changing");
        Reopen();
        NextAt = Now + RETRY_WAIT;
    }

    private fun AwaitPurchase(Order: Need, Now: Long) {
        if (Refused && !Answered) return Retry(Order, Now);
        if (!Answered) {
            if (Now - ClickedAt <= ANSWER_TIMEOUT) return Warning(Order, Now);
            Log("no answer, the menu says " + ExperimentMenu.Slots().map {
                Entry: Slot -> ExperimentMenu.Name(Entry.item) to ExperimentMenu.Lore(Entry.item);
            }.filter {
                (Name: String, _: List<String>) -> Name.isNotBlank();
            });
            Unconfirmed = Order;
        }
        Bought.add(Order.Part);
        Buying = null;
        State = Phase.CRAFTING;
        Reopen();
    }

    private fun Menu(): Int {
        return ExperimentMenu.Screen()?.menu?.containerId ?: -1;
    }

    private fun Free(Player: LocalPlayer): Int {
        return Player.inventory.nonEquipmentItems.count(ItemStack::isEmpty);
    }

    private fun Number(Text: String): Double {
        return Text.replace(",", "").trimEnd('.').toDoubleOrNull() ?: 0.0;
    }

    private fun Log(Text: String) {
        JiggleClient.LOGGER.info("Museum Crafter: {}", Text);
    }
}