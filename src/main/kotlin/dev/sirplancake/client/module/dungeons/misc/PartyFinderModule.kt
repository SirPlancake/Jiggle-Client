package dev.sirplancake.client.module.dungeons.misc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.PartyFinderView;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.hypixel.MenuEdit;
import dev.sirplancake.client.util.hypixel.MenuEditor;
import dev.sirplancake.client.util.hypixel.MenuStep;
import dev.sirplancake.client.util.hypixel.StillMenu;
import dev.sirplancake.client.util.hypixel.Terminals;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import java.lang.ref.WeakReference;

object PartyFinderModule : Module {
    const val TITLE: String = "Party Finder";
    private const val AWAY_SECONDS: Float = 1.0f;
    private const val CLICK_SECONDS: Float = 0.25f;
    private val PAGES: Set<String> = setOf("Search Settings", "Select Floor", "Select Type", "Sort", "Class Level Range", "Dungeon Level Range", "Group Builder");

    override val ID: String = "party_finder";
    override val Name: String = "Party Finder";
    override val Description: String = "Replaces the dungeon Party Finder with a list of cards that show each party's floor, note, classes and requirements.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Other";
    override val Added: String = "1.1.1";
    override var Enabled: Boolean = false;

    private var FinderLevel: WeakReference<ClientLevel?> = WeakReference(null);
    private var DrawnAt: Long = 0L;
    private var ClickedAt: Long = 0L;
    private val Still: StillMenu = StillMenu();
    private var IsKuudra: Boolean = false;
    private var Latest: FinderMenu? = null;
    private val Editor: MenuEditor = MenuEditor(::OnFail, ::Reload) {
        Edit: MenuEdit -> Latest?.Find(Edit.Name)?.Values()?.getOrNull(Edit.Part);
    };
    private var View: PartyFinderView = MakeView();

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> if (Editor.IsBusy()) Edit(Game.gui.screen());
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return mapOf();
    }

    @JvmStatic
    fun Handles(Shown: Screen): Boolean {
        if (!Enabled || Shown !is AbstractContainerScreen<*>) return false;
        val Title: String = Terminals.TitleOf(Shown);
        val Level: ClientLevel? = Minecraft.getInstance().level;
        if (Editor.IsBusy()) {
            Follow(Shown, Title);
            return true;
        }
        if (Title == TITLE) {
            Follow(Shown, Title);
            FinderLevel = WeakReference(if (IsKuudra) null else Level);
            return !IsKuudra;
        }
        if (Title !in PAGES || Level == null || FinderLevel.get() !== Level) return false;
        Follow(Shown, Title);
        return true;
    }

    @JvmStatic
    fun Draw(Graphics: GuiGraphicsExtractor, MouseX: Int, MouseY: Int) {
        if (AnimationUtil.SecondsSince(DrawnAt) > AWAY_SECONDS) {
            View = MakeView();
            Still.Forget();
        }
        DrawnAt = System.nanoTime();
        View.Draw(Graphics, MouseX, MouseY);
    }

    @JvmStatic
    fun KeepsMouse(): Boolean {
        return Enabled && AnimationUtil.SecondsSince(DrawnAt) <= AWAY_SECONDS;
    }

    @JvmStatic
    fun Click(Shown: Screen, MouseX: Double, MouseY: Double, Button: Int) {
        if (Button != Terminals.LEFT_BUTTON && Button != Terminals.RIGHT_BUTTON) return;
        if (View.OverClose(MouseX, MouseY)) {
            Shown.onClose();
            return;
        }
        val Slot: Int = View.Press(MouseX, MouseY) ?: return;
        if (Editor.IsBusy()) {
            val Name: String = View.NameOf(Slot) ?: return;
            Editor.Add(View.Title(), MenuEdit(Name, listOf(MenuStep.Press(Name)), Leaves = true));
            return;
        }
        if (Shown !is AbstractContainerScreen<*> || !Still.Settled || AnimationUtil.SecondsSince(ClickedAt) < CLICK_SECONDS) return;
        val Game: Minecraft = Minecraft.getInstance();
        val Self: LocalPlayer = Game.player ?: return;
        ClickedAt = System.nanoTime();
        Game.gameMode?.handleContainerInput(Shown.menu.containerId, Slot, Button, ContainerInput.PICKUP, Self);
    }

    @JvmStatic
    fun Release() {
        View.Release();
    }

    @JvmStatic
    fun Scroll(Distance: Double): Boolean {
        View.Scroll(Distance);
        return true;
    }

    @JvmStatic
    fun Press(Event: KeyEvent): Boolean {
        return View.KeyPressed(Event) || (Event.key() != InputConstants.KEY_ESCAPE && !Minecraft.getInstance().options.keyInventory.matches(Event));
    }

    @JvmStatic
    fun Type(Text: String): Boolean {
        return View.Type(Text);
    }

    @JvmStatic
    fun Answers(Request: ClientboundOpenSignEditorPacket, Sign: SignBlockEntity): Boolean {
        return Editor.Answers(Request, Sign);
    }

    @JvmStatic
    fun HoldsScreen(Self: LocalPlayer): Boolean {
        if (!Editor.IsBusy()) return false;
        Self.containerMenu = Self.inventoryMenu;
        return true;
    }

    private fun MakeView(): PartyFinderView {
        return PartyFinderView(Editor::Waits, Editor::Add);
    }

    private fun Edit(Shown: Screen?) {
        val IsRead: Boolean = Shown != null && Handles(Shown) && Still.Settled;
        Editor.Tick(Shown, Shown?.let(Terminals::TitleOf) ?: "", if (IsRead) Latest?.let {
            Read: FinderMenu -> Read::Find;
        } else null);
    }

    private fun Reload() {
        Latest?.let(View::Show);
    }

    private fun OnFail() {
        View.Reset();
        Reload();
    }

    private fun Follow(Shown: AbstractContainerScreen<*>, Title: String) {
        if (Still.IsNew(Shown)) View.Refocus();
        val Now: List<ItemStack> = Still.Read(Shown, Terminals.ContainerSize(Shown.menu)) ?: return;
        val Read: FinderMenu = FinderMenu(Title, Now);
        if (Title == TITLE) IsKuudra = Read.IsKuudra;
        Latest = Read;
        if (!Editor.IsBusy() || Editor.IsPage(Title)) View.Show(Read);
    }
}
