package dev.sirplancake.client.version;

import com.mojang.brigadier.suggestion.Suggestions as Results;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.commands.SharedSuggestionProvider;
import java.util.concurrent.CompletableFuture;

object Suggestions {
    fun Players(Source: FabricClientCommandSource, Builder: SuggestionsBuilder): CompletableFuture<Results> {
        return SharedSuggestionProvider.suggest(Source.onlinePlayerNames, Builder);
    }
}