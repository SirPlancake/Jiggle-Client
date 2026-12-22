package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.dungeons.misc.SpiritESPModule;
import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void OnShouldRender(CallbackInfoReturnable<Boolean> Info, @Local(argsOnly = true) Entity Target) {
        if (HidePlayersModule.INSTANCE.Hidden(Target) || SpiritESPModule.INSTANCE.Hidden(Target)) Info.setReturnValue(false);
    }
}