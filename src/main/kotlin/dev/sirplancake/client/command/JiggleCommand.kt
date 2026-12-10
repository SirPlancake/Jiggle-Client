package dev.sirplancake.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import dev.sirplancake.client.screen.GUIEditScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;

object JiggleCommand {
    fun Register() {
        ClientCommandRegistrationCallback.EVENT.register {
            Dispatcher: CommandDispatcher<FabricClientCommandSource>, _ ->
            Dispatcher.register(ClientCommands.literal("jc")
                .executes {
                    Command.SINGLE_SUCCESS;
                }
                .then(ClientCommands.literal("gui").executes {
                    OpenGUIEditor();
                }));
        };
    }

    private fun OpenGUIEditor(): Int {
        val Game: Minecraft = Minecraft.getInstance();
        Game.schedule {
            Game.gui.setScreen(GUIEditScreen());
        };
        return Command.SINGLE_SUCCESS;
    }
}
