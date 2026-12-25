package dev.sirplancake.client.util.hypixel;

import net.fabricmc.loader.api.FabricLoader;

object OtherTerminals {
    const val NO_SLOT: Int = -1;
    private const val ODIN: String = "odin";
    private const val ODIN_SOLVER: String = "com.odtheking.odin.features.impl.boss.TerminalSolver";
    private const val ODIN_TERMINALS: String = "com.odtheking.odin.utils.skyblock.dungeon.terminals.TerminalUtils";
    private const val DEVONIAN: String = "devonian";
    private const val DEVONIAN_SOLVER: String = "com.github.synnerz.devonian.features.dungeons.solvers.TerminalSolvers";
    private const val DEVONIAN_TERMINAL: String = "com.github.synnerz.devonian.features.dungeons.solvers.TerminalData";
    private const val DEVONIAN_MOUSE: String = "com.github.synnerz.devonian.utils.render.Render2D\$Mouse";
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
        val Terminal: Any = Call(Class.forName(ODIN_TERMINALS), "getCurrentTerm", null) ?: return null;
        val Type: Any = Call(Terminal.javaClass, "getType", Terminal) ?: return null;
        val Grid: Any = Call(Type.javaClass, "getGUI", Type) ?: return null;
        return Field(Grid.javaClass.superclass, "hoveredSlotIndex", Grid) as Int? ?: NO_SLOT;
    }

    private fun DevonianSlot(): Int? {
        val Terminal: Any = Field(Class.forName(DEVONIAN_SOLVER), "currentSolver", null) ?: return null;
        val Type: Class<*> = Class.forName(DEVONIAN_TERMINAL);
        if (Call(Type, "useCustomGui", Terminal) != true) return null;
        val Mouse: Class<*> = Class.forName(DEVONIAN_MOUSE);
        val Pointer: Any? = Field(Mouse, INSTANCE, null);
        val X: Int = (Call(Mouse, "getX", Pointer) as Double).toInt();
        val Y: Int = (Call(Mouse, "getY", Pointer) as Double).toInt();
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
