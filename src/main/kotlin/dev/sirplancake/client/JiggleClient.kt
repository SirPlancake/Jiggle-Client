package dev.sirplancake.client;

import dev.sirplancake.client.command.JiggleCommand;
import dev.sirplancake.client.config.ConfigManager;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.module.ModuleManager;
import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.update.UpdateReminder;
import dev.sirplancake.client.update.Updater;
import dev.sirplancake.client.update.VersionChecker;
import dev.sirplancake.client.util.ChatTarget;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import dev.sirplancake.client.util.hypixel.ServerClock;
import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

object JiggleClient : ClientModInitializer {
    const val MOD_ID: String = "jiggle-client";
    const val NAME: String = "Jiggle Client";
    val LOGGER: Logger = LoggerFactory.getLogger(NAME);

    override fun onInitializeClient() {
        JiggleCommand.Register();
        HUDManager.Register();
        ServerClock.Register();
        DungeonScore.Register();
        ChatTarget.Register();
        ModuleManager.Register();
        ConfigManager.Register();
        JiggleKeys.Register();
        Updater.Start();
        VersionChecker.Start();
        UpdateReminder.Register();
    }
}
