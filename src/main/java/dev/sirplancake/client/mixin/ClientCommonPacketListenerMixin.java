package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.misc.other.LagDetectorModule;
import dev.sirplancake.client.util.hypixel.ServerClock;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
public class ClientCommonPacketListenerMixin {
    @Inject(method = "handlePing", at = @At("TAIL"))
    private void OnPing(ClientboundPingPacket Packet, CallbackInfo Info) {
        ServerClock.OnPing();
        LagDetectorModule.OnPing();
    }
}
