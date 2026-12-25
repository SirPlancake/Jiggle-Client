package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.ChatUtil;
import dev.sirplancake.client.util.hypixel.Terminals;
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

class FinderEditor(private val OnFail: () -> Unit, private val OnDone: () -> Unit) {
    companion object {
        const val BACK: String = "Go Back";
        private const val TIMEOUT_SECONDS: Float = 6.0f;
        private const val SAME_MENU_SECONDS: Float = 1.0f;
        private const val RENAME_SECONDS: Float = 0.15f;
    }

    private val Edits: ArrayDeque<FinderEdit> = ArrayDeque();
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
            Edit: FinderEdit -> Edit.Name == Name;
        };
    }

    fun Add(Title: String, Edit: FinderEdit) {
        if (Edits.lastOrNull()?.Leaves == true) return;
        if (Edits.isEmpty()) Begin();
        Page = Title;
        Edits.addLast(Edit);
    }

    fun Clear() {
        Edits.clear();
    }

    fun Answers(Request: ClientboundOpenSignEditorPacket, Sign: SignBlockEntity): Boolean {
        val Asked: FinderStep.Sign = Current() as? FinderStep.Sign ?: return false;
        SignEditor.Answer(Request, listOf(Asked.Text) + SignEditor.Lines(Request, Sign).drop(1));
        Step++;
        return true;
    }

    fun Tick(Shown: Screen?, Title: String, Menu: FinderMenu?) {
        val Edit: FinderEdit = Edits.firstOrNull() ?: return;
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
        if (Menu == null || Self.containerMenu !== Container) return;
        val Next: FinderStep? = Current();
        if (Next is FinderStep.Anvil) Rename(Self, Container, Next.Text);
        if (Next is FinderStep.Press) Press(Self, Container, Title, Menu, Next.Name);
        if (Next == null) Return(Self, Container, Title, Menu, Edit);
    }

    private fun Current(): FinderStep? {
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

    private fun Press(Self: LocalPlayer, Container: AbstractContainerMenu, Title: String, Menu: FinderMenu, Name: String) {
        val Found: FinderItem? = Menu.Find(Name);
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

    private fun Return(Self: LocalPlayer, Container: AbstractContainerMenu, Title: String, Menu: FinderMenu, Edit: FinderEdit) {
        if (IsClicked(Container)) return;
        if (Title != Page) {
            val Back: FinderItem = Menu.Find(BACK) ?: return;
            Click(Self, Container, Back.Slot);
            return;
        }
        val Value: String? = Menu.Find(Edit.Name)?.Values()?.getOrNull(Edit.Part);
        if (Edit.Wanted != null && !Edit.Wanted.equals(Value, true)) {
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
