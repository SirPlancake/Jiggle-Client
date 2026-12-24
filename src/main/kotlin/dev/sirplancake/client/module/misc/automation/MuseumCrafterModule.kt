package dev.sirplancake.client.module.misc.automation;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.profile.HypixelAPI;
import dev.sirplancake.client.profile.NetworthCalculator;
import dev.sirplancake.client.profile.ProfileProblem;
import dev.sirplancake.client.profile.SkyBlockItem;
import dev.sirplancake.client.profile.WorthSource;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.JsonUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

object MuseumCrafterModule : Module {
    private const val MILLION: Double = 1_000_000.0;
    private const val THOUSAND: Double = 1_000.0;
    private const val MILESTONE_XP: Int = 100;
    private const val MAX_MILESTONE: Int = 30;
    private const val MAX_LIMIT: Int = 500;
    private const val LISTED: Int = 10;
    private val UPGRADES: List<String> = listOf(
        "enchantments", "modifier", "rarity_upgrades", "upgrade_level", "dungeon_item_level", "hot_potato_count", "gems", "dye_item", "skin", "runes",
        "ethermerge", "tuned_transmission", "ability_scroll", "power_ability_scroll", "art_of_war_count", "artOfPeaceApplied", "stats_book", "jalapeno_count",
        "polarvoid", "wet_book_count", "wood_singularity_count", "farming_for_dummies_count", "mana_disintegrator_count", "talisman_enrichment",
        "divan_powder_coating", "mithril_infusion", "drill_part_engine", "drill_part_fuel_tank", "drill_part_upgrade_module", "hook", "line", "sinker"
    );
    private const val PROFILE_SEPARATOR: String = "/";
    private const val HEARD_MILLIS: Long = 1_800_000L;
    private val DONATED: Regex = Regex("^You donated your (.+) to the .+ section of the Museum!");
    private val PROFILE: Regex = Regex("^Profile ID: ([0-9a-f-]+)");
    private const val SET_SUFFIX: String = " Set";
    private const val MUSEUM: String = "Museum";
    private const val SEPARATOR: String = ",";

    override val ID: String = "museum_crafter";
    override val Name: String = "Museum Crafter";
    override val Description: String = "Buys materials and Supercrafts the cheapest missing Museum items up to a milestone. Type /jc museum to see the plan.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Automation";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val Milestone: IntSetting = IntSetting("milestone", 5);
    private val Limit: IntSetting = IntSetting("limit", 5);
    private val Priority: StringSetting = StringSetting("priority", MuseumPriority.VALUE.Label);
    private val ClickDelay: IntSetting = IntSetting("click_delay", 350);
    private val AutoDonate: BooleanSetting = BooleanSetting("auto_donate", false);
    private val Crafted: StringSetting = StringSetting("crafted", "");
    private val Donatable: StringSetting = StringSetting("donatable", "");
    private val Unfinished: StringSetting = StringSetting("unfinished", "");
    override val Stored: List<Setting<*>> = listOf(Milestone, Limit, Priority, ClickDelay, AutoDonate, Crafted, Donatable, Unfinished);

    private var Runner: MuseumRunner? = null;
    private val HeardDonated: MutableMap<String, Long> = linkedMapOf();
    private val HeardCrafted: MutableMap<String, Long> = linkedMapOf();
    private val Library: MuseumBook? by lazy {
        MuseumBook.Find(FabricLoader.getInstance().configDir);
    };
    private var ResumeSpent: Double? = null;
    private val Locked: MutableMap<String, MutableSet<String>> = linkedMapOf();
    private var ResumeBlocked: Set<String> = setOf();
    private var Loading: Boolean = false;
    private var Request: Int = 0;
    private var Playing: String = "";

    override fun Register() {
        UseEntityCallback.EVENT.register {
            _: Player, World: Level, _: InteractionHand, Target: Entity, _: EntityHitResult? ->
            if (World.isClientSide) MuseumDonator.RememberClick(Target.boundingBox.center);
            InteractionResult.PASS;
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Museum" to listOf(
            SettingRows.Choice("Craft First", Priority, MuseumPriority.entries.map(MuseumPriority::Label)),
            SettingRows.Toggle("Auto Donate", AutoDonate).Danger(),
            SettingRows.Slider("Milestone", Milestone, 1, MAX_MILESTONE),
            SettingRows.Slider("Coin Limit (M)", Limit, 1, MAX_LIMIT),
            SettingRows.Slider("Delay (ms)", ClickDelay, 200, 1000)
        ));
    }

    @JvmStatic
    fun OnManualClose() {
        Runner?.Stop("Stopped, you closed the menu.");
        MuseumDonator.OnManualClose();
        if (ExperimentMenu.Title().contains(MUSEUM)) ResumeSpent = null;
    }

    private fun Hear(Text: String) {
        val Now: Long = System.currentTimeMillis();
        PROFILE.find(Text)?.let {
            Found: MatchResult -> Playing = Found.groupValues[1];
        };
        DONATED.find(Text)?.let {
            Found: MatchResult ->
            HeardDonated[Playing + PROFILE_SEPARATOR + Found.groupValues[1]] = Now;
            Library?.let {
                Book: MuseumBook ->
                MuseumDonator.Hear(Found.groupValues[1], Book);
                ForgetGift(Found.groupValues[1], Book);
            };
        };
        MuseumRunner.CRAFTED.find(Text)?.let {
            Found: MatchResult -> HeardCrafted[Playing + PROFILE_SEPARATOR + Found.groupValues[1].trim()] = Now;
        };
        Runner?.Hear(Text);
    }

    private fun ForgetGift(Name: String, Book: MuseumBook) {
        Donatable.Value = Entries(Donatable).filterNot {
            Entry: String -> IsSame(Entry.substringBefore(PROFILE_SEPARATOR), Playing) && Book.Matches(Entry.substringAfter(PROFILE_SEPARATOR), Name);
        }.joinToString(SEPARATOR);
    }

    private fun Recent(Heard: Map<String, Long>): Set<String> {
        val Now: Long = System.currentTimeMillis();
        return Heard.filter {
            Entry: Map.Entry<String, Long> -> Now - Entry.value < HEARD_MILLIS && Entry.key.startsWith(Playing + PROFILE_SEPARATOR);
        }.keys.map {
            Entry: String -> Entry.substringAfter(PROFILE_SEPARATOR);
        }.toSet();
    }

    fun Forget() {
        if (Runner != null || Loading) return ChatUtil.Send("Stop Museum Crafter first.");
        Crafted.Value = "";
        Donatable.Value = "";
        Unfinished.Value = "";
        HeardCrafted.clear();
        Locked.clear();
        ChatUtil.Send("Forgot which items were crafted. Anything you haven't donated or don't have can be crafted again.");
    }

    fun Halt() {
        val Waiting: Boolean = ResumeSpent != null;
        ResumeSpent = null;
        if (Loading) return CancelLoading();
        val Active: MuseumRunner = Runner ?: return ChatUtil.Send(if (Waiting) "I won't carry on after donating." else "Museum Crafter isn't running.");
        Active.Stop("Stopped.");
    }

    fun Prepare(Begin: Boolean) {
        Load(Begin, null);
    }

    private fun Resume() {
        val Spent: Double = ResumeSpent ?: return;
        Load(true, Spent);
    }

    private fun CancelLoading() {
        Loading = false;
        Request++;
        ChatUtil.Send("Museum Crafter stopped.");
    }

    private fun Load(Begin: Boolean, Spent: Double?) {
        if (!Enabled) return ChatUtil.Send("Turn on Museum Crafter in Miscellaneous > Automation first.");
        if (!HypixelUtil.IsSkyBlock()) return ChatUtil.Send("Join SkyBlock first.");
        if (Runner != null || Loading) return ChatUtil.Send("Museum Crafter is already running.");
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return;
        val Held: List<CompoundTag> = Player.inventory.mapNotNull {
            Stack: ItemStack -> Stack.get(DataComponents.CUSTOM_DATA)?.copyTag();
        };
        val Target: Int = Milestone.Value * MILESTONE_XP;
        val Coins: Double = Limit.Value * MILLION;
        val Made: List<String> = Entries(Crafted);
        val Gifts: List<String> = Entries(Donatable);
        val Parts: List<String> = Entries(Unfinished);
        val Profile: String = Playing;
        val Donations: Set<String> = Recent(HeardDonated);
        val Crafts: Set<String> = Recent(HeardCrafted);
        val Blocked: Set<String> = if (Spent == null) setOf() else ResumeBlocked;
        val Closed: Map<String, Set<String>> = Locked.mapValues {
            Entry: Map.Entry<String, MutableSet<String>> -> Entry.value.toSet();
        };
        if (Begin) ResumeSpent = null;
        Loading = true;
        Request++;
        val Asked: Int = Request;
        HypixelAPI.LoadMuseum(Player.gameProfile.name, {
            Source: WorthSource, Museum: JsonObject, Bazaar: JsonObject ->
            if (Profile.isNotEmpty() && !IsSame(Profile, Source.ProfileID ?: "")) throw ProfileProblem("Hypixel's API still shows another profile. Try again in a few minutes.");
            val Session: MuseumSession = Session(Source, Museum, Bazaar, Held, Target, Coins);
            Session.Spent = Spent ?: 0.0;
            Session.Blocked.addAll(Blocked + Closed[Session.ProfileID].orEmpty());
            Remember(Session, Made, Donations, Crafts);
            Session.Gifts.addAll(OnProfile(Gifts, Session.ProfileID) - Session.Donated);
            Session.AddParts(OnProfile(Parts, Session.ProfileID), Held.groupingBy {
                Data: CompoundTag -> Data.getStringOr("id", "");
            }.eachCount());
            Session to Session.Plan();
        }, {
            (Session: MuseumSession, Plan: MuseumPlan) ->
            if (Asked == Request) {
                Loading = false;
                Save(Session);
                Show(Plan, Begin, Spent != null);
                if (Begin && Plan.Goals.isNotEmpty()) Launch(Session, Plan);
            }
        }, {
            Reason: String ->
            if (Asked == Request) {
                Loading = false;
                ChatUtil.Send(Reason);
            }
        });
    }

    private fun Session(Source: WorthSource, Museum: JsonObject, Bazaar: JsonObject, Held: List<CompoundTag>, Target: Int, Coins: Double): MuseumSession {
        val Book: MuseumBook = MuseumBook.Find(FabricLoader.getInstance().configDir) ?: throw ProfileProblem("Museum Crafter needs Skyblocker or NotEnoughUpdates for its recipes.");
        if (JsonUtil.Find(Source.Member, "inventory", "inv_contents") == null) throw ProfileProblem("Turn on the inventory API in your SkyBlock settings, so I can see what you have.");
        val Carried: List<SkyBlockItem> = NetworthCalculator.Carried(Source.Member);
        val Stock: MutableMap<String, Int> = HashMap();
        Carried.forEach {
            Item: SkyBlockItem -> Stock.merge(Item.ID, Item.Count, Int::plus);
        };
        JsonUtil.Branch(Source.Member, "inventory", "sacks_counts")?.entrySet()?.forEach {
            Entry: Map.Entry<String, JsonElement> -> Stock.merge(Entry.key, Entry.value.asInt, Int::plus);
        };
        val Donated: Set<String> = JsonUtil.Branch(Museum, "items")?.keySet()?.map(Book::Base)?.toSet() ?: setOf();
        val Copies: Map<String, List<CompoundTag>> = (Carried.map(SkyBlockItem::Extra) + Held).groupBy {
            Data: CompoundTag -> Data.getStringOr("id", "");
        };
        val Owned: Set<String> = Copies.keys + Copies.keys.map(Book::Base);
        val Plain: Set<String> = Copies.filterValues {
            Found: List<CompoundTag> -> Found.none(::IsUpgraded);
        }.keys;
        return MuseumSession(Book, Prices(Bazaar), Donated, Owned, Stock, Target, Coins, MuseumPriority.Of(Priority.Value), Plain, Source.ProfileID ?: "");
    }

    private fun Entries(Source: StringSetting): List<String> {
        return Source.Value.split(SEPARATOR).filter(String::isNotEmpty);
    }

    private fun OnProfile(Entries: List<String>, ProfileID: String): List<String> {
        return Entries.filter {
            Entry: String -> Entry.contains(PROFILE_SEPARATOR) && IsSame(Entry.substringBefore(PROFILE_SEPARATOR), ProfileID);
        }.map {
            Entry: String -> Entry.substringAfter(PROFILE_SEPARATOR);
        };
    }

    private fun IsSame(First: String, Second: String): Boolean {
        return First.replace("-", "") == Second.replace("-", "");
    }

    private fun Remember(Session: MuseumSession, Made: List<String>, Donations: Set<String>, Crafts: Set<String>) {
        val Mine: List<String> = Made.filter {
            Entry: String -> !Entry.contains(PROFILE_SEPARATOR) || Entry.startsWith(Session.ProfileID + PROFILE_SEPARATOR);
        }.map {
            Entry: String -> Entry.substringAfter(PROFILE_SEPARATOR);
        };
        val Given: List<String> = Donations.mapNotNull(Session.Book::Entry);
        val Fresh: List<String> = Crafts.mapNotNull(Session.Book::Entry).filter(Session.Owned::contains);
        Session.Made.addAll((Mine + Given + Fresh).filter {
            ID: String -> ID !in Session.Donated;
        });
    }

    private fun Save(Session: MuseumSession) {
        Store(Crafted, Session.ProfileID, Session.Made);
        Store(Donatable, Session.ProfileID, Session.Gifts);
        Store(Unfinished, Session.ProfileID, Session.Parts);
    }

    private fun Store(Goal: StringSetting, ProfileID: String, IDs: Collection<String>) {
        val Others: List<String> = Entries(Goal).filter {
            Entry: String -> Entry.contains(PROFILE_SEPARATOR) && !Entry.startsWith(ProfileID + PROFILE_SEPARATOR);
        };
        Goal.Value = (Others + IDs.map {
            ID: String -> ProfileID + PROFILE_SEPARATOR + ID;
        }).joinToString(SEPARATOR);
    }

    private fun Prices(Bazaar: JsonObject): Map<String, Double> {
        val Products: JsonObject = JsonUtil.Branch(Bazaar, "products") ?: JsonObject();
        return Products.entrySet().associate {
            Entry: Map.Entry<String, JsonElement> -> Entry.key to (JsonUtil.Number(Entry.value.asJsonObject, "quick_status", "buyPrice") ?: 0.0);
        }.filterValues {
            Price: Double -> Price > 0.0;
        };
    }

    private fun Show(Plan: MuseumPlan, Begin: Boolean, Quiet: Boolean) {
        JiggleClient.LOGGER.info("Museum Crafter: {} XP, plan reaches {} of {} for {} coins: {}", Plan.Start, Plan.End, Plan.Target, Plan.Cost.toLong(), Plan.Goals.joinToString {
            Goal: MuseumGoal -> Goal.Name + " (" + Coins(Goal.Cost) + ")";
        });
        if (Plan.Start >= Plan.Target) return ChatUtil.Send("You already have enough for milestone " + Milestone.Value + ".");
        if (Plan.Goals.isEmpty()) return ChatUtil.Send("There's nothing I can craft within your " + Limit.Value + "M limit.");
        if (Quiet) return ChatUtil.Send("Carrying on with " + Plan.Goals.size + " more items, about " + Coins(Plan.Cost) + " coins.");
        val Result: String = if (Plan.End >= Plan.Target) "reaches milestone " + Milestone.Value else "gets to milestone " + Plan.End / MILESTONE_XP + ", not " + Milestone.Value;
        ChatUtil.Send("Museum XP: " + Plan.Start + ". Crafting " + Plan.Goals.size + " items for about " + Coins(Plan.Cost) + " coins " + Result + ".");
        if (Plan.Kept.isNotEmpty()) ChatUtil.Send("You already have " + Plan.Kept.size + " you haven't donated, so I'll leave those out: " + Short(Plan.Kept));
        if (Begin) return;
        ChatUtil.Send("To craft: " + Short(Plan.Goals.map(MuseumGoal::Name)));
        ChatUtil.Send("Type /jc museum start to begin.");
    }

    private fun Short(Names: List<String>): String {
        val Rest: Int = Names.size - LISTED;
        return Names.take(LISTED).joinToString() + if (Rest > 0) " and " + Rest + " more." else ".";
    }

    private fun Launch(Session: MuseumSession, Plan: MuseumPlan) {
        val Before: Int = Session.Made.size;
        val SpentBefore: Double = Session.Spent;
        val Active: MuseumRunner = MuseumRunner(Session, ClickDelay.Value.toLong(), {
            _: String -> Save(Session);
        }, {
            Why: String ->
            val Full: Boolean = Runner?.Full == true;
            Runner = null;
            ResumeSpent = if (Full) Session.Spent else null;
            ResumeBlocked = Session.Blocked.toSet();
            Locked.getOrPut(Session.ProfileID) {
                linkedSetOf();
            }.addAll(Session.Locked);
            val Total: Int = Session.Made.size - Before;
            ExperimentMenu.Close();
            ChatUtil.Send(Why + Skipped(Session) + " Crafted " + Total + " items for " + Coins(Session.Spent - SpentBefore) + " coins." + if (Total > 0 || Full) " " + NextStep(Full) else "");
        }, {
            Expected: Double -> ChatUtil.Send("This will cost more than planned, about " + Coins(Expected) + " coins in total.");
        });
        Runner = Active;
        Active.Start(Plan);
    }

    private fun Tick(Game: Minecraft) {
        val Active: MuseumRunner = Runner ?: return Donate(Game);
        if (!Enabled || Game.player == null || !HypixelUtil.IsSkyBlock()) return Active.Stop("Stopped.");
        Active.Tick(Game);
    }

    private fun Skipped(Session: MuseumSession): String {
        if (Session.Locked.isEmpty()) return "";
        return " Skipped " + Session.Locked.size + " locked recipes.";
    }

    private fun NextStep(Full: Boolean): String {
        if (!AutoDonate.Value) return if (Full) "Donate them, then start again." else "Donate them at the Museum.";
        return if (Full) "Look at the Museum NPC and I'll donate them, then carry on." else "Look at the Museum NPC and I'll donate them.";
    }

    private fun Donate(Game: Minecraft) {
        if (!Enabled || !AutoDonate.Value || Loading || Game.player == null || !HypixelUtil.IsSkyBlock()) return MuseumDonator.Reset();
        MuseumDonator.Tick(Game, ClickDelay.Value.toLong(), ::Gifts, ::Resume);
    }

    private fun Gifts(): List<MuseumGift> {
        val Book: MuseumBook = Library ?: return listOf();
        val Player: LocalPlayer = Minecraft.getInstance().player ?: return listOf();
        val Copies: Map<String, List<CompoundTag>> = Player.inventory.mapNotNull {
            Stack: ItemStack -> Stack.get(DataComponents.CUSTOM_DATA)?.copyTag();
        }.groupBy {
            Data: CompoundTag -> Data.getStringOr("id", "");
        };
        val Given: Set<String> = Recent(HeardDonated);
        val Loose: Set<String> = Player.inventory.nonEquipmentItems.map(ExperimentMenu::SkyBlockID).toSet();
        if (Playing.isEmpty()) return listOf();
        return OnProfile(Entries(Donatable), Playing).distinct().filter {
            ID: String -> Book.Pieces(ID).all {
                Piece: String -> Copies[Piece]?.none(::IsUpgraded) == true;
            } && Given.none {
                Shown: String -> Book.Matches(ID, Shown);
            };
        }.map {
            ID: String ->
            val Pieces: List<String> = Book.Pieces(ID);
            MuseumGift(ID, Book.Name(ID), Pieces, Pieces.map(Book::ItemName) + Book.Name(ID).removeSuffix(SET_SUFFIX), (Pieces - Loose).map(Book::ItemName));
        };
    }

    private fun IsUpgraded(Data: CompoundTag): Boolean {
        return UPGRADES.any(Data::contains);
    }

    private fun Coins(Amount: Double): String {
        if (Amount >= MILLION) return String.format("%.1fM", Amount / MILLION);
        if (Amount >= THOUSAND) return String.format("%.1fk", Amount / THOUSAND);
        return Amount.toLong().toString();
    }
}