package dev.sirplancake.client.util.hypixel;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

object OtherTerminals {
    const val NO_SLOT: Int = -1;
    private const val ODIN: String = "odin";
    private const val ODIN_SOLVER: String = "com.odtheking.odin.features.impl.boss.TerminalSolver";
    private const val ODIN_TERMINALS: String = "com.odtheking.odin.utils.skyblock.dungeon.terminals.TerminalUtils";
    private const val ODIN_MENUS: String = "com.odtheking.odin.utils.ui.widget.CustomGUIImpl";
    private const val DEVONIAN: String = "devonian";
    private const val DEVONIAN_SOLVER: String = "com.github.synnerz.devonian.features.dungeons.solvers.TerminalSolvers";
    private const val DEVONIAN_TERMINAL: String = "com.github.synnerz.devonian.features.dungeons.solvers.TerminalData";
    private const val INSTANCE: String = "INSTANCE";

    fun HoveredSlot(): Int? {
        return Ask(ODIN, ::OdinSlot) ?: Ask(DEVONIAN, ::DevonianSlot);
    }

    private fun Ask(ID: String, Find: () -> Int?): Int? {
        if (!FabricLoader.getInstance().isModLoaded(ID)) return null;
        return runCatching(Find).getOrNull();
    }

    private fun OdinSlot(): Int? {
        val Solver: Class<*> = Class.forName(ODIN_SOLVER);
        if (Call(Solver, "getCustomGuiEnabled", Field(Solver, INSTANCE, null)) != true) return null;
        return runCatching(::OdinMenuSlot).getOrElse {
            OdinGridSlot();
        };
    }

    /**
     *  Finds the hovered slot in the menus of Odin 0.4.2 and newer.
     *  @returns The slot, or NO_SLOT when nothing is hovered.
     *  @throws NoSuchFieldException when Odin is older.
    **/

    private fun OdinMenuSlot(): Int {
        val Menus: List<*> = Field(Class.forName(ODIN_MENUS), "overlays", null) as List<*>;
        val Shown: Any = Menus.filterNotNull().firstOrNull {
            Menu: Any -> Field(Menu.javaClass, "active", Menu) == true;
        } ?: return NO_SLOT;
        return Call(Shown.javaClass, "hovered", Shown) as? Int ?: NO_SLOT;
    }

    private fun OdinGridSlot(): Int? {
        val Terminal: Any = Call(Class.forName(ODIN_TERMINALS), "getCurrentTerm", null) ?: return null;
        val Type: Any = Call(Terminal.javaClass, "getType", Terminal) ?: return null;
        val Grid: Any = Call(Type.javaClass, "getGUI", Type) ?: return null;
        return Field(Grid.javaClass.superclass, "hoveredSlotIndex", Grid) as Int? ?: NO_SLOT;
    }

    private fun DevonianSlot(): Int? {
        val Terminal: Any = Field(Class.forName(DEVONIAN_SOLVER), "currentSolver", null) ?: return null;
        val Type: Class<*> = Class.forName(DEVONIAN_TERMINAL);
        if (Call(Type, "useCustomGui", Terminal) != true) return null;
        val Game: Minecraft = Minecraft.getInstance();
        val X: Int = Game.mouseHandler.getScaledXPos(Game.window).toInt();
        val Y: Int = Game.mouseHandler.getScaledYPos(Game.window).toInt();
        return Type.getMethod("getSlotCustom", Int::class.java, Int::class.java).invoke(Terminal, X, Y) as Int? ?: NO_SLOT;
    }

    private fun Field(Owner: Class<*>, Name: String, Target: Any?): Any? {
        return Owner.getDeclaredField(Name).apply {
            isAccessible = true;
        }.get(Target);
    }

    private fun Call(Owner: Class<*>, Name: String, Target: Any?): Any? {
        return Owner.getMethod(Name).apply {
            isAccessible = true;
        }.invoke(Target);
    }
}
