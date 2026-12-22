package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.misc.SpiritBears;
import dev.sirplancake.client.util.hypixel.DeadMobs;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "handleEntityEvent(B)V", at = @At("HEAD"))
    private void OnHandleEntityEvent(byte Event, CallbackInfo Info) {
        DungeonScore.INSTANCE.OnEntityEvent((LivingEntity) (Object) this, Event);
        DeadMobs.INSTANCE.OnEntityEvent((LivingEntity) (Object) this, Event);
        SpiritBears.INSTANCE.OnEntityEvent((LivingEntity) (Object) this, Event);
    }
}
