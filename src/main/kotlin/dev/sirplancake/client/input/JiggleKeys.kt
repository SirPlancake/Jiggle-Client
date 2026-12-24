package dev.sirplancake.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.screen.ConfigScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

object JiggleKeys {
    private val CATEGORY: KeyMapping.Category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(JiggleClient.MOD_ID, "main"));
    val OPEN_MENU: KeyMapping = KeyMapping("key.jiggle-client.open_menu", InputConstants.KEY_RSHIFT, CATEGORY);
    val PEEK_CHAT: KeyMapping = KeyMapping("key.jiggle-client.peek_chat", InputConstants.KEY_Z, CATEGORY);

    fun Register() {
        KeyMappingHelper.registerKeyMapping(OPEN_MENU);
        KeyMappingHelper.registerKeyMapping(PEEK_CHAT);
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft ->
            while (OPEN_MENU.consumeClick()) Game.gui.setScreen(ConfigScreen(null));
        };
    }
}
