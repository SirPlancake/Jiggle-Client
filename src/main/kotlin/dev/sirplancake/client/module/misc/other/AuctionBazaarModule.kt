package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.profile.Market;
import dev.sirplancake.client.screen.MarketSearchScreen;
import dev.sirplancake.client.screen.MarketView;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.hypixel.MenuEdit;
import dev.sirplancake.client.util.hypixel.MenuEditor;
import dev.sirplancake.client.util.hypixel.MenuItem;
import dev.sirplancake.client.util.hypixel.StillMenu;
import dev.sirplancake.client.util.hypixel.Terminals;
import dev.sirplancake.client.version.SignEditor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import java.lang.ref.WeakReference;

object AuctionBazaarModule : Module {
    const val MOST_STARS: Int = 10;
    private const val CARETS: String = "^^^^^^^^^^^^^^^";
    private const val PROMPT: String = "Enter query";
    private const val LINE_LENGTH: Int = 15;
    private const val MISREAD: String = "null";
    private const val CREATE: String = "Create";
    private const val LASTS: String = "Auction Duration";
    private const val BREAK: String = "\n";
    private const val AWAY_SECONDS: Float = 1.0f;
    private const val CLICK_SECONDS: Float = 0.25f;
    private val PAGES: Regex = Regex("Auctions Browser|Auctions: .*|Create (?:BIN )?Auction");

    override val ID: String = "market_search";
    override val Name: String = "Auction & Bazaar";
    override val Description: String = "Replaces the search sign of the Auction House and Bazaar with a search that suggests items, and can show the auctions in their own menu.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Other";
    override val Added: String = "1.1.0";
    override var Enabled: Boolean = false;
    val MaxLevel: BooleanSetting = BooleanSetting("max_level", false);
    val Stars: IntSetting = IntSetting("stars", 0, 0..MOST_STARS);
    private val Bazaar: MarketPlace = MarketPlace("Bazaar", "Bazaar", "bazaar", Market::Products);
    val AuctionHouse: MarketPlace = MarketPlace("Auction House", "Auction", "auction_house", Market::Auctions);
    private val Custom: BooleanSetting = BooleanSetting("auction_house_menu", false);
    private val Durations: StringSetting = StringSetting("durations", "1 Hour\n6 Hours\n12 Hours\n1 Day\n2 Days");
    override val Stored: List<Setting<*>> = listOf(Bazaar.Searches, AuctionHouse.Searches, Custom, MaxLevel, Stars, Bazaar.Saved, AuctionHouse.Saved, Durations);
    private val Places: List<MarketPlace> = listOf(Bazaar, AuctionHouse);
    private val Still: StillMenu = StillMenu();
    private val Editor: MenuEditor = MenuEditor(::Reload, ::Reload);
    private var Latest: MarketMenu? = null;
    private var Source: WeakReference<Screen?> = WeakReference(null);
    private var View: MarketView? = null;
    private var DrawnAt: Long = 0L;
    private var ClickedAt: Long = 0L;

    override fun Register() {
        ScreenEvents.AFTER_INIT.register {
            _: Minecraft, Open: Screen, _: Int, _: Int -> if (PlaceOf(Open) != null) Market.Latest();
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> if (Editor.IsBusy()) Edit(Game.gui.screen());
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Auction" to listOf(
            SettingRows.Toggle("Search", AuctionHouse.Searches),
            SettingRows.Toggle("Custom Menu", Custom)
        ), "Bazaar" to listOf(
            SettingRows.Toggle("Search", Bazaar.Searches)
        ));
    }

    @JvmStatic
    fun Handles(Shown: Screen): Boolean {
        if (!Enabled || !Custom.Value || Shown !is AbstractContainerScreen<*>) return false;
        val Title: String = Terminals.TitleOf(Shown);
        if (!PAGES.matches(Title) && (Title != LASTS || !Editor.IsBusy())) return false;
        Follow(Shown, Title);
        return true;
    }

    @JvmStatic
    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (AnimationUtil.SecondsSince(DrawnAt) > AWAY_SECONDS) {
            View?.Leave();
            View = null;
            Still.Forget();
        }
        DrawnAt = System.nanoTime();
        Viewed().Draw(Graphics, MouseX, MouseY);
    }

    @JvmStatic
    fun KeepsMouse(): Boolean {
        return Enabled && AnimationUtil.SecondsSince(DrawnAt) <= AWAY_SECONDS;
    }

    @JvmStatic
    fun Click(Shown: Screen, MouseX: Double, MouseY: Double, Button: Int) {
        val Open: MarketView = View ?: return;
        if (Button != Terminals.LEFT_BUTTON && Button != Terminals.RIGHT_BUTTON) return;
        if (Open.OverClose(MouseX, MouseY)) {
            Open.Leave();
            Shown.onClose();
            return;
        }
        val Target: MarketPress = Open.Press(MouseX, MouseY) ?: return;
        if (Shown !is AbstractContainerScreen<*> || (!Send(Shown, Target.Item, Target.Button ?: Button) && !Editor.IsBusy())) Open.ResetForm();
    }

    @JvmStatic
    fun Release() {
        View?.Release();
    }

    @JvmStatic
    fun Scroll(Distance: Double): Boolean {
        View?.Scroll(Distance);
        return true;
    }

    @JvmStatic
    fun Press(Event: KeyEvent): Boolean {
        return View?.KeyPressed(Event) == true;
    }

    @JvmStatic
    fun Type(Text: String): Boolean {
        return View?.Type(Text) == true;
    }

    @JvmStatic
    fun Answers(Request: ClientboundOpenSignEditorPacket, Sign: SignBlockEntity): Boolean {
        return Editor.Answers(Request, Sign) || Opens(Request, Sign);
    }

    @JvmStatic
    fun HoldsScreen(Self: LocalPlayer): Boolean {
        if (!Editor.IsBusy()) return false;
        Self.containerMenu = Self.inventoryMenu;
        return true;
    }

    fun Opens(Request: ClientboundOpenSignEditorPacket, Sign: SignBlockEntity): Boolean {
        val Game: Minecraft = Minecraft.getInstance();
        val Place: MarketPlace = PlaceOf(Game.gui.screen()) ?: return false;
        val Lines: List<String> = SignEditor.Lines(Request, Sign);
        if (Lines[2] != CARETS || !Lines[3].equals(PROMPT, true)) return false;
        Game.gui.setScreen(MarketSearchScreen(Place, (Lines[0] + " " + Lines[1]).trim()) {
            Query: String? -> SignEditor.Answer(Request, if (Query == null) Lines else Split(Query) + Lines.drop(2));
        });
        return true;
    }

    fun Split(Query: String): List<String> {
        val Text: String = if (Query.startsWith(MISREAD, true)) "\"" + Query + "\"" else Query;
        val Cut: Int = Text.lastIndexOf(' ', LINE_LENGTH);
        if (Text.length <= LINE_LENGTH || Cut <= 0) return listOf(Text.take(LINE_LENGTH), "");
        return listOf(Text.take(Cut), Text.drop(Cut + 1).take(LINE_LENGTH).trim());
    }

    private fun Viewed(): MarketView {
        return View ?: MarketView(AuctionHouse.Name, Minecraft.getInstance().gui.screen()?.let(Terminals::TitleOf)?.startsWith(CREATE) == true, {
            Durations.Value.split(BREAK);
        }, Editor::Add).also {
            Made: MarketView -> View = Made;
        };
    }

    private fun Follow(Shown: AbstractContainerScreen<*>, Title: String) {
        val Size: Int = Terminals.ContainerSize(Shown.menu);
        val Now: List<ItemStack> = Still.Read(Shown, if (Title.startsWith(CREATE)) Shown.menu.slots.size else Size) ?: return Continue(Shown);
        Source = WeakReference(Shown);
        val Read: MarketMenu = MarketMenu(Title, Now, Size);
        Latest = Read;
        if (Title == LASTS) Read.Durations().takeIf(List<String>::isNotEmpty)?.let {
            Found: List<String> -> Durations.Value = Found.joinToString(BREAK);
        };
        if (!Editor.IsBusy() || Editor.IsPage(Title)) Viewed().Show(Read);
    }

    private fun Edit(Shown: Screen?) {
        val IsRead: Boolean = Shown != null && Handles(Shown) && Still.Settled && Shown === Source.get();
        Editor.Tick(Shown, Shown?.let(Terminals::TitleOf) ?: "", if (IsRead) Latest?.let {
            Read: MarketMenu -> Read::Named;
        } else null);
    }

    private fun Reload() {
        Latest?.let {
            Read: MarketMenu -> View?.Show(Read);
        };
        View?.ResetForm();
    }

    private fun Continue(Shown: AbstractContainerScreen<*>) {
        val Step: MarketPress = View?.NextStep() ?: return;
        if (Still.Settled && Send(Shown, Step.Item, Step.Button ?: Terminals.LEFT_BUTTON)) View?.Stepped(Step.Item);
    }

    private fun Send(Shown: AbstractContainerScreen<*>, Item: MarketItem, Button: Int): Boolean {
        if (Editor.IsBusy() || Shown !== Source.get() || AnimationUtil.SecondsSince(ClickedAt) < CLICK_SECONDS) return false;
        if (MenuItem(Item.Slot, Shown.menu.getSlot(Item.Slot).item).Name != Item.Name) return false;
        val Game: Minecraft = Minecraft.getInstance();
        val Self: LocalPlayer = Game.player ?: return false;
        ClickedAt = System.nanoTime();
        Game.gameMode?.handleContainerInput(Shown.menu.containerId, Item.Slot, Button, ContainerInput.PICKUP, Self);
        return true;
    }

    private fun PlaceOf(Open: Screen?): MarketPlace? {
        if (!Enabled || Open !is AbstractContainerScreen<*>) return null;
        return Places.firstOrNull {
            Place: MarketPlace -> Place.Searches.Value && Open.title.string.contains(Place.Title);
        };
    }
}