package dev.sirplancake.client.version;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.world.level.block.entity.SignBlockEntity;

object SignEditor {
    fun Lines(Request: ClientboundOpenSignEditorPacket, Sign: SignBlockEntity): List<String> {
        return Sign.getText(Request.isFrontText).getMessages(false).map(Component::getString);
    }

    fun Answer(Request: ClientboundOpenSignEditorPacket, Lines: List<String>) {
        Minecraft.getInstance().connection?.send(ServerboundSignUpdatePacket(Request.pos, Request.isFrontText, Lines[0], Lines[1], Lines[2], Lines[3]));
    }
}