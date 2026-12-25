package dev.sirplancake.client.module.misc.other;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.profile.Market;
import dev.sirplancake.client.screen.MarketSearchScreen;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.version.SignEditor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.world.level.block.entity.SignBlockEntity;

object MarketSearchModule : Module {
    const val MOST_STARS: Int = 10;
    private const val CARETS: String = "^^^^^^^^^^^^^^^";
    private const val PROMPT: String = "Enter query";
    private const val LINE_LENGTH: Int = 15;
    private const val MISREAD: String = "null";

    override val ID: String = "market_search";
    override val Name: String = "Market Search";
    override val Description: String = "Replaces the search sign of the Bazaar and Auction House with a search that suggests items and keeps your last searches.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Other";
    override val Added: String = "1.1.0";
    override var Enabled: Boolean = false;
    val MaxLevel: BooleanSetting = BooleanSetting("max_level", false);
    val Stars: IntSetting = IntSetting("stars", 0, 0..MOST_STARS);
    private val Bazaar: MarketPlace = MarketPlace("Bazaar", "Bazaar", "bazaar", Market::Products);
    val AuctionHouse: MarketPlace = MarketPlace("Auction House", "Auction", "auction_house", Market::Auctions);
    override val Stored: List<Setting<*>> = listOf(Bazaar.Shown, AuctionHouse.Shown, MaxLevel, Stars, Bazaar.Saved, AuctionHouse.Saved);

    override fun Register() {
        ScreenEvents.AFTER_INIT.register {
            _: Minecraft, Open: Screen, _: Int, _: Int -> if (PlaceOf(Open) != null) Market.Latest();
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Search In" to listOf(
            SettingRows.Toggle("Bazaar", Bazaar.Shown),
            SettingRows.Toggle("Auction House", AuctionHouse.Shown)
        ));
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

    private fun PlaceOf(Open: Screen?): MarketPlace? {
        if (!Enabled || Open !is AbstractContainerScreen<*>) return null;
        return listOf(Bazaar, AuctionHouse).firstOrNull {
            Place: MarketPlace -> Place.Shown.Value && Open.title.string.contains(Place.Title);
        };
    }
}