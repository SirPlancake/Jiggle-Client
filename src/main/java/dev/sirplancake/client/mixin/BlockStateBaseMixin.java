package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.misc.FuckDioriteModule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public class BlockStateBaseMixin {
    @Inject(method = "getDestroyProgress", at = @At("HEAD"), cancellable = true)
    private void OnDestroyProgress(Player Miner, BlockGetter World, BlockPos Spot, CallbackInfoReturnable<Float> Info) {
        if (!Miner.level().isClientSide()) return;
        BlockState Original = FuckDioriteModule.OriginalOf(Spot, (BlockState) (Object) this);
        if (Original != null) Info.setReturnValue(Original.getDestroyProgress(Miner, World, Spot));
    }
}
