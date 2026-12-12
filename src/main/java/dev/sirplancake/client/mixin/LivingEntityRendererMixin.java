package dev.sirplancake.client.mixin;

import dev.sirplancake.client.util.EntityHighlightUtil;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void OnExtractRenderState(LivingEntity Entity, LivingEntityRenderState State, float PartialTick, CallbackInfo Info) {
        State.outlineColor = EntityHighlightUtil.INSTANCE.Outline(Entity, State.outlineColor);
    }
}
