package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.automation.AutoTerminalsModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void OnSetSlot(ClientboundContainerSetSlotPacket Packet, CallbackInfo Info) {
        if (Minecraft.getInstance().isSameThread()) AutoTerminalsModule.OnSlotUpdate();
    }

    @Inject(method = "handleContainerContent", at = @At("TAIL"))
    private void OnSetContent(ClientboundContainerSetContentPacket Packet, CallbackInfo Info) {
        if (Minecraft.getInstance().isSameThread()) AutoTerminalsModule.OnSlotUpdate();
    }
}
