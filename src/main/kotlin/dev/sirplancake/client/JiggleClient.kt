package dev.sirplancake.client;

import dev.sirplancake.client.command.JiggleCommand;
import dev.sirplancake.client.hud.HUDManager;
import dev.sirplancake.client.input.JiggleKeys;
import dev.sirplancake.client.update.VersionChecker;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

object JiggleClient : ClientModInitializer {
    const val MOD_ID: String = "jiggleclient";
    const val NAME: String = "Jiggle Client";
    val LOGGER: Logger = LoggerFactory.getLogger(NAME);
    
    override fun onInitializeClient() {
        JiggleCommand.Register();
        HUDManager.Register();
        JiggleKeys.Register();
        VersionChecker.Start();
        if (FabricLoader.getInstance().isDevelopmentEnvironment) MaximizeOnStart();
    }

    private fun MaximizeOnStart() {
        ClientLifecycleEvents.CLIENT_STARTED.register {
            Client: Minecraft -> GLFW.glfwMaximizeWindow(Client.window.handle());
        };
    }
}