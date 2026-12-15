package dev.sirplancake.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import dev.sirplancake.client.screen.ConfigScreen;
import dev.sirplancake.client.screen.GUIEditScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.commands.SharedSuggestionProvider;

object JiggleCommand {
    fun Register() {
        ClientCommandRegistrationCallback.EVENT.register {
            Dispatcher: CommandDispatcher<FabricClientCommandSource>, _ ->
            Dispatcher.register(ClientCommands.literal("jc")
                .executes {
                    Command.SINGLE_SUCCESS;
                }
                .then(ClientCommands.literal("gui").executes {
                    Open(GUIEditScreen());
                })
                .then(ClientCommands.literal("config").executes {
                    Open(ConfigScreen(null));
                })
                .then(ProfileViewer())
                .then(ClientCommands.literal("demo").executes {
                    Open(ConfigScreen(null, true));
                }));
            if (PersonalViewerModule.Enabled) {
                Dispatcher.register(ProfileViewer().requires {
                    _: FabricClientCommandSource -> PersonalViewerModule.Enabled;
                });
            }
        };
    }

    private fun ProfileViewer(): LiteralArgumentBuilder<FabricClientCommandSource> {
        return ClientCommands.literal("pv")
            .executes {
                OpenProfile("");
            }
            .then(ClientCommands.argument("player", StringArgumentType.word())
                .suggests {
                    Context: CommandContext<FabricClientCommandSource>, Builder: SuggestionsBuilder -> SharedSuggestionProvider.suggest(Context.source.onlinePlayerNames, Builder);
                }
                .executes {
                    Context: CommandContext<FabricClientCommandSource> -> OpenProfile(StringArgumentType.getString(Context, "player"));
                });
    }

    private fun OpenProfile(Name: String): Int {
        ProfileCommand.Open(Name);
        return Command.SINGLE_SUCCESS;
    }

    private fun Open(Target: Screen): Int {
        val Game: Minecraft = Minecraft.getInstance();
        Game.schedule {
            Game.gui.setScreen(Target);
        };
        return Command.SINGLE_SUCCESS;
    }
}
