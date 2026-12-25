package dev.sirplancake.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.module.dungeons.misc.FinderEdit;
import dev.sirplancake.client.module.dungeons.misc.FinderItem;
import dev.sirplancake.client.module.dungeons.misc.FinderStep;
import dev.sirplancake.client.screen.widget.BaseWidget;
import dev.sirplancake.client.screen.widget.InputWidget;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.StepperWidget;
import dev.sirplancake.client.util.AnimationUtil;
import net.minecraft.client.input.KeyEvent;

class FinderField private constructor(private val Item: FinderItem, private val Kind: Kinds, private val Choices: Map<String, String>, private val OnEdit: (FinderEdit) -> Unit) {
    private enum class Kinds {
        CHOICE,
        LEVEL,
        RANGE,
        NOTE,
        SEARCH
    }

    companion object {
        const val SEARCH_PAGE: String = "Search Settings";
        const val GROUP_PAGE: String = "Group Builder";
        private const val ANY: String = "Any";
        private const val EMPTY: String = "None";
        private const val HIGHEST_LEVEL: Int = 50;
        private const val NOTE_LENGTH: Int = 50;
        private const val SEARCH_LENGTH: Int = 15;
        private const val STEP_SECONDS: Float = 0.6f;
        private val VERBS: List<String> = listOf("Select ", "Set ", "Enter ");
        private val ENDS: List<String> = listOf("Enter Min Level", "Enter Max Level");
        private val FLOORS: Map<String, String> = listOf("Entrance", "Floor I", "Floor II", "Floor III", "Floor IV", "Floor V", "Floor VI", "Floor VII").associateWith {
            Floor: String -> Floor;
        };
        private val TYPES: Map<String, String> = linkedMapOf("Catacombs" to "The Catacombs", "Master Mode" to "Master Mode The Catacombs");
        private val SORTS: Map<String, String> = listOf("Recently Created", "Highest Dungeon Level", "Largest Group Size").associateWith {
            Sort: String -> Sort;
        };

        fun Of(Page: String, Item: FinderItem, OnEdit: (FinderEdit) -> Unit): FinderField? {
            if (Page != SEARCH_PAGE && Page != GROUP_PAGE) return null;
            val Values: List<String> = Item.Values();
            val Choices: Map<String, String> = ChoicesOf(Page, Item.Name);
            val Kind: Kinds = when {
                Values.isEmpty() -> return null;
                Choices.isNotEmpty() -> if (Values.first() in Choices.values) Kinds.CHOICE else return null;
                Values.size > 1 -> Kinds.RANGE;
                "Level" in Item.Name -> Kinds.LEVEL;
                "Note" in Item.Name -> Kinds.NOTE;
                "Search" in Item.Name -> Kinds.SEARCH;
                else -> return null;
            };
            return FinderField(Item, Kind, Choices, OnEdit);
        }

        private fun ChoicesOf(Page: String, Name: String): Map<String, String> {
            val Any: Map<String, String> = if (Page == SEARCH_PAGE) mapOf(ANY to ANY) else mapOf();
            return when {
                "Sort" in Name -> SORTS;
                "Floor" in Name -> Any + FLOORS;
                "Type" in Name -> Any + TYPES;
                else -> mapOf();
            };
        }
    }

    val Label: String = VERBS.fold(Item.Name) {
        Name: String, Verb: String -> Name.removePrefix(Verb);
    };
    private val Saved: MutableList<String> = Item.Values().toMutableList();
    private val Stepped: MutableMap<Int, Int> = sortedMapOf();
    private var SteppedAt: Long = 0L;
    val Widgets: List<BaseWidget> = Saved.indices.map(::Make);

    fun Shows(Values: List<String>): Boolean {
        return Saved == Values;
    }

    fun IsTyping(): Boolean {
        return Widgets.any(BaseWidget::IsTyping);
    }

    fun HasOverlay(): Boolean {
        return Widgets.any(BaseWidget::HasOverlay);
    }

    fun IsActive(): Boolean {
        return IsTyping() || HasOverlay() || Stepped.isNotEmpty();
    }

    fun Update() {
        if (!IsTyping() && AnimationUtil.SecondsSince(SteppedAt) > STEP_SECONDS) Send();
    }

    fun Press(MouseX: Int, MouseY: Int) {
        Widgets.forEachIndexed {
            Index: Int, Widget: BaseWidget ->
            if (Widget is InputWidget) PressInput(Index, Widget, MouseX, MouseY) else Widget.MouseClicked(MouseX, MouseY);
        };
        if (Widgets.none {
            Widget: BaseWidget -> Widget.IsOver(MouseX, MouseY);
        }) Send();
    }

    fun KeyPressed(Event: KeyEvent): Boolean {
        val Index: Int = Widgets.indexOfFirst(BaseWidget::IsTyping);
        if (Index < 0) {
            if (!HasOverlay() || Event.key() != InputConstants.KEY_ESCAPE) return false;
            Widgets.forEach(BaseWidget::Blur);
            return true;
        }
        val Widget: BaseWidget = Widgets[Index];
        if (Widget is InputWidget && Event.key() == InputConstants.KEY_ESCAPE) Widget.SetText(Saved[Index]);
        Widget.KeyPressed(Event.key(), Event.modifiers());
        if (Widget is InputWidget && !Widget.Focused) Commit(Index, Widget.Text());
        return true;
    }

    fun Type(Text: String) {
        Widgets.forEach {
            Widget: BaseWidget -> Widget.CharTyped(Text);
        };
    }

    fun Refocus() {
        Widgets.forEach(BaseWidget::Refocus);
    }

    fun Drop() {
        Widgets.filter(BaseWidget::IsTyping).forEach(BaseWidget::Blur);
        Stepped.clear();
    }

    private fun Make(Index: Int): BaseWidget {
        val Value: String = Saved[Index];
        return when (Kind) {
            Kinds.CHOICE -> SelectWidget(Choices.keys.toList(), Choices.filterValues(Value::equals).keys) {
                Chosen: Set<String> -> Choices[Chosen.single()]?.let {
                    Name: String -> Commit(Index, Name);
                };
            };
            Kinds.LEVEL, Kinds.RANGE -> StepperWidget(0, HIGHEST_LEVEL, Value.toIntOrNull() ?: 0, {
                Level: Int -> if (Level == 0 && Kind == Kinds.LEVEL) EMPTY else Level.toString();
            }) {
                Level: Int ->
                Stepped[Index] = Level;
                SteppedAt = System.nanoTime();
            };
            else -> InputWidget(Value, if (Kind == Kinds.NOTE) NOTE_LENGTH else SEARCH_LENGTH, {
                Letter: Char -> !Letter.isISOControl() && Letter != '§';
            }, {
                _: String ->
            }).apply {
                Placeholder = EMPTY;
            };
        };
    }

    private fun PressInput(Index: Int, Input: InputWidget, MouseX: Int, MouseY: Int) {
        if (Input.IsOver(MouseX, MouseY)) {
            Input.Focused = true;
            Input.MouseClicked(MouseX, MouseY);
            return;
        }
        if (!Input.Focused) return;
        Input.Focused = false;
        Commit(Index, Input.Text());
    }

    private fun Send() {
        val Changes: Map<Int, Int> = Stepped.toMap();
        Stepped.clear();
        Changes.forEach {
            Change: Map.Entry<Int, Int> -> Commit(Change.key, if (Change.value == 0 && Kind == Kinds.LEVEL) "" else Change.value.toString());
        };
    }

    private fun Commit(Index: Int, Text: String) {
        val Next: String = if (Kind == Kinds.NOTE) Text.trim().ifEmpty {
            Saved[Index];
        } else Text.trim();
        (Widgets[Index] as? InputWidget)?.SetText(Next);
        if (Next == Saved[Index]) return;
        Saved[Index] = Next;
        val Checked: Boolean = Kind != Kinds.NOTE && Kind != Kinds.SEARCH;
        OnEdit(FinderEdit(Item.Name, listOf(FinderStep.Press(Item.Name)) + Steps(Index, Next), Index, if (Checked) Next else null));
    }

    private fun Steps(Index: Int, Text: String): List<FinderStep> {
        return when (Kind) {
            Kinds.CHOICE -> listOf(FinderStep.Press(Text));
            Kinds.RANGE -> listOf(FinderStep.Press(ENDS[Index]), FinderStep.Sign(Text));
            Kinds.NOTE -> listOf(FinderStep.Anvil(Text));
            else -> listOf(FinderStep.Sign(Text));
        };
    }
}
