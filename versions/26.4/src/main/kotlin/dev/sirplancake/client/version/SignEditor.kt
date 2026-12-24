package dev.sirplancake.client.version;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.world.level.block.entity.SignBlockEntity;

object SignEditor {
    fun Lines(Request: ClientboundOpenSignEditorPacket, Sign: SignBlockEntity): List<String> {
        return Sign.getText(Request.slot).getMessages(false).map(Component::getString);
    }

    fun Answer(Request: ClientboundOpenSignEditorPacket, Lines: List<String>) {
        Minecraft.getInstance().connection?.send(ServerboundSignUpdatePacket(Request.pos, Lines, Request.slot));
    }
}