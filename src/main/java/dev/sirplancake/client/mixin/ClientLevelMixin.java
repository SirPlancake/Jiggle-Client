package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.misc.FuckDioriteModule;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    @ModifyVariable(method = "setServerVerifiedBlockState", at = @At("HEAD"), argsOnly = true)
    private BlockState OnServerBlock(BlockState State, BlockPos Spot) {
        return FuckDioriteModule.Replace(Spot, State);
    }
}
