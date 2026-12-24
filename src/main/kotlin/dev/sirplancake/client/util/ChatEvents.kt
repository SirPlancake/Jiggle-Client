package dev.sirplancake.client.util;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.network.chat.Component;

object ChatEvents {
    fun Register(Listener: (Component, Boolean) -> Unit) {
        ClientReceiveMessageEvents.GAME.register(Listener);
        ClientReceiveMessageEvents.GAME_CANCELED.register(Listener);
    }
}
