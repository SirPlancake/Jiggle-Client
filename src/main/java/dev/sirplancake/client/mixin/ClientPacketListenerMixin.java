package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.automation.AutoTerminalsModule;
import dev.sirplancake.client.module.mining.render.PowderChestESPModule;
import dev.sirplancake.client.util.hypixel.map.PaperMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "handleBlockUpdate", at = @At("TAIL"))
    private void OnBlockUpdate(ClientboundBlockUpdatePacket Packet, CallbackInfo Info) {
        if (Minecraft.getInstance().isSameThread()) PowderChestESPModule.OnBlockUpdate(Packet.getPos(), Packet.getBlockState());
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At("TAIL"))
    private void OnBlockUpdates(ClientboundSectionBlocksUpdatePacket Packet, CallbackInfo Info) {
        if (Minecraft.getInstance().isSameThread()) Packet.runUpdates(PowderChestESPModule::OnBlockUpdate);
    }

    @Inject(method = "handleMapItemData", at = @At("TAIL"))
    private void OnMapData(ClientboundMapItemDataPacket Packet, CallbackInfo Info) {
        Minecraft Game = Minecraft.getInstance();
        if (Game.isSameThread()) PaperMap.OnMapData(Game.level, Packet.mapId(), Packet.colorPatch().isPresent());
    }

    @Inject(method = "handleContainerSetSlot", at = @At("TAIL"))
    private void OnSetSlot(ClientboundContainerSetSlotPacket Packet, CallbackInfo Info) {
        if (Minecraft.getInstance().isSameThread()) AutoTerminalsModule.OnSlotUpdate();
    }

    @Inject(method = "handleContainerContent", at = @At("TAIL"))
    private void OnSetContent(ClientboundContainerSetContentPacket Packet, CallbackInfo Info) {
        if (Minecraft.getInstance().isSameThread()) AutoTerminalsModule.OnSlotUpdate();
    }
}
