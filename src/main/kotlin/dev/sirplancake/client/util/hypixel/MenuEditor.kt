package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.version.SignEditor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.level.block.entity.SignBlockEntity;

class MenuEditor(private val OnFail: () -> Unit, private val OnDone: () -> Unit, private val ValueOf: (MenuEdit) -> String? = {
    _: MenuEdit -> null;
}) {
    companion object {
        const val BACK: String = "Go Back";
        private const val TIMEOUT_SECONDS: Float = 6.0f;
        private const val SAME_MENU_SECONDS: Float = 1.0f;
        private const val RENAME_SECONDS: Float = 0.15f;
    }

    private val Edits: ArrayDeque<MenuEdit> = ArrayDeque();
    private var Page: String = "";
    private var Step: Int = 0;
    private var StartedAt: Long = 0L;
    private var ClickedAt: Long = 0L;
    private var ClickedMenu: Int = -1;
    private var RenamedAt: Long? = null;

    fun IsBusy(): Boolean {
        return Edits.isNotEmpty();
    }

    fun IsPage(Title: String): Boolean {
        return Title == Page;
    }

    fun Waits(Name: String): Boolean {
        return Edits.any {
            Edit: MenuEdit -> Edit.Name == Name;
        };
    }

    fun Add(Title: String, Edit: MenuEdit) {
        if (Edits.lastOrNull()?.Leaves == true) return;
        if (Edits.isEmpty()) Begin();
        Page = Title;
        Edits.addLast(Edit);
    }

    fun Clear() {
        Edits.clear();
    }

    fun Answers(Request: ClientboundOpenSignEditorPacket, Sign: SignBlockEntity): Boolean {
        val Asked: MenuStep.Sign = Current() as? MenuStep.Sign ?: return false;
        SignEditor.Answer(Request, listOf(Asked.Text) + SignEditor.Lines(Request, Sign).drop(1));
        Step++;
        return true;
    }

    fun Tick(Shown: Screen?, Title: String, Find: ((String) -> MenuItem?)?) {
        val Edit: MenuEdit = Edits.firstOrNull() ?: return;
        val Self: LocalPlayer? = Minecraft.getInstance().player;
        if (Self == null || Shown !is AbstractContainerScreen<*>) {
            Edits.clear();
            OnFail();
            return;
        }
        if (AnimationUtil.SecondsSince(StartedAt) > TIMEOUT_SECONDS) {
            Fail(Self, "I couldn't change " + Edit.Name + ", Hypixel took too long.");
            return;
        }
        val Container: AbstractContainerMenu = Shown.menu;
        if (Find == null || Self.containerMenu !== Container) return;
        val Next: MenuStep? = Current();
        if (Next is MenuStep.Anvil) Rename(Self, Container, Next.Text);
        if (Next is MenuStep.Press) Press(Self, Container, Title, Find, Next.Name);
        if (Next == null) Return(Self, Container, Title, Find, Edit);
    }

    private fun Current(): MenuStep? {
        return Edits.firstOrNull()?.Steps?.getOrNull(Step);
    }

    private fun Begin() {
        Step = 0;
        StartedAt = System.nanoTime();
        RenamedAt = null;
    }

    private fun Finish() {
        Edits.removeFirst();
        Begin();
        OnDone();
    }

    private fun Fail(Self: LocalPlayer, Why: String) {
        Edits.clear();
        ChatUtil.Send(Why);
        if (Self.containerMenu === Self.inventoryMenu) Minecraft.getInstance().gui.setScreen(null);
        OnFail();
    }

    private fun Press(Self: LocalPlayer, Container: AbstractContainerMenu, Title: String, Find: (String) -> MenuItem?, Name: String) {
        val Found: MenuItem? = Find(Name);
        if (Found == null) {
            if (Title != Page && !IsClicked(Container)) Fail(Self, "I couldn't find " + Name + " here.");
            return;
        }
        Click(Self, Container, Found.Slot);
        Step++;
        if (Edits.first().Leaves) Finish();
    }

    private fun Rename(Self: LocalPlayer, Container: AbstractContainerMenu, Text: String) {
        if (Container !is AnvilMenu || Container.getSlot(AnvilMenu.INPUT_SLOT).item.isEmpty) return;
        val Since: Long? = RenamedAt;
        if (Since == null) {
            RenamedAt = System.nanoTime();
            Container.setItemName(Text);
            Self.connection.send(ServerboundRenameItemPacket(Text));
            return;
        }
        if (AnimationUtil.SecondsSince(Since) < RENAME_SECONDS) return;
        Click(Self, Container, AnvilMenu.RESULT_SLOT);
        Step++;
    }

    private fun Return(Self: LocalPlayer, Container: AbstractContainerMenu, Title: String, Find: (String) -> MenuItem?, Edit: MenuEdit) {
        if (IsClicked(Container)) return;
        if (Title != Page) {
            val Back: MenuItem = Find(BACK) ?: return;
            Click(Self, Container, Back.Slot);
            return;
        }
        if (Edit.Wanted != null && !Edit.Wanted.equals(ValueOf(Edit), true)) {
            Fail(Self, "Hypixel didn't accept your change to " + Edit.Name + ".");
            return;
        }
        Finish();
    }

    private fun IsClicked(Container: AbstractContainerMenu): Boolean {
        return Container.containerId == ClickedMenu && AnimationUtil.SecondsSince(ClickedAt) < SAME_MENU_SECONDS;
    }

    private fun Click(Self: LocalPlayer, Container: AbstractContainerMenu, Slot: Int) {
        ClickedMenu = Container.containerId;
        ClickedAt = System.nanoTime();
        Minecraft.getInstance().gameMode?.handleContainerInput(Container.containerId, Slot, Terminals.LEFT_BUTTON, ContainerInput.PICKUP, Self);
    }
}
