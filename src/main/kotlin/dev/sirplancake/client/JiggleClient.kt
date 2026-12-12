package dev.sirplancake.client;

import dev.sirplancake.client.command.JiggleCommand;
import dev.sirplancake.client.config.ConfigManager;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.module.ModuleManager;
import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.update.VersionChecker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

object JiggleClient : ClientModInitializer {
    const val MOD_ID: String = "jiggleclient";
    const val NAME: String = "Jiggle Client";
    val LOGGER: Logger = LoggerFactory.getLogger(NAME);

    override fun onInitializeClient() {
        JiggleCommand.Register();
        HUDManager.Register();
        ModuleManager.Register();
        ConfigManager.Load();
        ClientLifecycleEvents.CLIENT_STOPPING.register {
            _: Minecraft -> ConfigManager.Save();
        };
        JiggleKeys.Register();
        VersionChecker.Start();
    }
}
