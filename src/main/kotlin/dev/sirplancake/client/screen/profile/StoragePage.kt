package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.Networth;
import dev.sirplancake.client.profile.SkyBlockProfile;
import dev.sirplancake.client.profile.Storage;
import dev.sirplancake.client.profile.StorageSheet;
import dev.sirplancake.client.profile.WorthItem;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.GAP;
import dev.sirplancake.client.screen.profile.ProfilePainter.Companion.PADDING;

class StoragePage {
    companion object {
        private const val LIST_WIDTH: Int = 204;
        private const val ENTRY_HEIGHT: Int = 30;
        private const val ENTRY_SPACE: Int = 33;
        private const val ENTRY_ICON: Int = 22;
        private const val HEADER_HEIGHT: Int = 48;
        private const val NUMBER_SIZE: Int = 28;
        private const val NUMBER_SPACE: Int = 34;
        private const val SLOT_SIZE: Int = 54;
        private const val SLOT_SPACE: Int = 62;
        private const val SIDE_GAP: Int = 16;
        private const val ROWS: Int = 5;
    }

    private var Chosen: String = "";
    private var Number: Int = 0;

    fun Draw(Painter: ProfilePainter, Profile: SkyBlockProfile): Int {
        val Result: Networth = Profile.Worth ?: return Painter.Message(Profile.WorthProblem ?: "Loading...");
        if (Result.Storages.isEmpty()) {
            Painter.Hidden(0, 0, Painter.Width, Painter.Height);
            return Painter.Height + GAP;
        }
        val Open: Storage = Result.Storages.firstOrNull {
            Entry: Storage -> Entry.Name == Chosen;
        } ?: Result.Storages.first();
        val Height: Int = maxOf(Painter.Height, ENTRY_SPACE * Result.Storages.size, HEADER_HEIGHT + SLOT_SPACE * ROWS + PADDING);
        DrawList(Painter, Result.Storages, Open);
        Painter.Card(LIST_WIDTH + GAP, 0, Painter.Width - LIST_WIDTH - GAP, Height);
        DrawHeader(Painter, Open);
        DrawSlots(Painter, Open, Height);
        return Height + GAP;
    }

    private fun DrawList(Painter: ProfilePainter, Storages: List<Storage>, Open: Storage) {
        Storages.forEachIndexed {
            Index: Int, Entry: Storage ->
            val Y: Int = ENTRY_SPACE * Index;
            Painter.Button(0, Y, LIST_WIDTH, ENTRY_HEIGHT, Entry === Open) {
                Chosen = Entry.Name;
                Number = 0;
            };
            Painter.Item(ProfileIcons.Of(Entry.Name), GAP, Y + (ENTRY_HEIGHT - ENTRY_ICON) / 2, ENTRY_ICON);
            Painter.Text(Entry.Name, GAP * 2 + ENTRY_ICON, Y + ENTRY_HEIGHT / 2);
        };
    }

    private fun DrawHeader(Painter: ProfilePainter, Open: Storage) {
        val Left: Int = Painter.Width - PADDING - NUMBER_SPACE * Open.Sheets.size + NUMBER_SPACE - NUMBER_SIZE;
        Painter.Text(Open.Name, LIST_WIDTH + GAP + PADDING, HEADER_HEIGHT / 2);
        if (Open.Sheets.size > 1) Open.Sheets.forEachIndexed {
            Index: Int, Sheet: StorageSheet ->
            val X: Int = Left + NUMBER_SPACE * Index;
            Painter.Button(X, (HEADER_HEIGHT - NUMBER_SIZE) / 2, NUMBER_SIZE, NUMBER_SIZE, Index == Shown(Open)) {
                Number = Index;
            };
            Painter.Text(Sheet.Name, X + (NUMBER_SIZE - Painter.TextWidth(Sheet.Name)) / 2, HEADER_HEIGHT / 2);
        };
    }

    private fun DrawSlots(Painter: ProfilePainter, Open: Storage, Height: Int) {
        val Sheet: StorageSheet = Open.Sheets[Shown(Open)];
        val Rows: Int = (Sheet.Slots.size + Sheet.Columns - 1) / Sheet.Columns;
        val Indent: Int = if (Sheet.Side > 0) SIDE_GAP else 0;
        val Left: Int = (LIST_WIDTH + GAP + Painter.Width - SLOT_SPACE * Sheet.Columns - Indent) / 2;
        val Top: Int = (HEADER_HEIGHT + Height - PADDING - SLOT_SPACE * Rows) / 2;
        Sheet.Slots.forEachIndexed {
            Index: Int, Item: WorthItem? ->
            val Column: Int = Index % Sheet.Columns;
            val X: Int = Left + SLOT_SPACE * Column + (if (Column >= Sheet.Side) Indent else 0);
            val Y: Int = Top + SLOT_SPACE * (Index / Sheet.Columns);
            if (Item == null) Painter.Card(X, Y, SLOT_SIZE, SLOT_SIZE) else WorthSlot.Draw(Painter, Item, Open.Name, X, Y, SLOT_SIZE);
        };
    }

    private fun Shown(Open: Storage): Int {
        return Number.coerceAtMost(Open.Sheets.lastIndex);
    }
}