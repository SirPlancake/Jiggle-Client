package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.misc.FuckDioriteModule;
import dev.sirplancake.client.module.dungeons.misc.MageBeamModule;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    @ModifyVariable(method = "setServerVerifiedBlockState", at = @At("HEAD"), argsOnly = true)
    private BlockState OnServerBlock(BlockState State, BlockPos Spot) {
        return FuckDioriteModule.Replace(Spot, State);
    }

    @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V", at = @At("HEAD"), cancellable = true)
    private void OnParticle(ParticleOptions Kind, boolean Unlimited, boolean Always, double X, double Y, double Z, double SpeedX, double SpeedY, double SpeedZ, CallbackInfo Info) {
        if (Kind.getType() != ParticleTypes.FIREWORK || SpeedX != 0.0 || SpeedY != 0.0 || SpeedZ != 0.0) return;
        if (MageBeamModule.OnFirework(new Vec3(X, Y, Z))) Info.cancel();
    }
}
