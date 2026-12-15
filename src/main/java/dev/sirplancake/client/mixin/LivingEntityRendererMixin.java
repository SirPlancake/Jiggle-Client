package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import dev.sirplancake.client.util.EntityHighlightUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void OnExtractRenderState(LivingEntity Entity, LivingEntityRenderState State, float PartialTick, CallbackInfo Info) {
        State.outlineColor = EntityHighlightUtil.INSTANCE.Outline(Entity, State.outlineColor);
        HidePlayersModule.INSTANCE.Apply(Entity, State);
    }

    @Inject(method = SUBMIT, at = @At("HEAD"))
    private void OnSubmitStart(LivingEntityRenderState State, PoseStack Pose, SubmitNodeCollector Collector, CameraRenderState Camera, CallbackInfo Info) {
        HidePlayersModule.INSTANCE.Begin(State);
    }

    @Inject(method = SUBMIT, at = @At("RETURN"))
    private void OnSubmitEnd(LivingEntityRenderState State, PoseStack Pose, SubmitNodeCollector Collector, CameraRenderState Camera, CallbackInfo Info) {
        HidePlayersModule.INSTANCE.End();
    }

    @ModifyConstant(method = SUBMIT, constant = @Constant(intValue = 654311423))
    private int OnSeeThroughColor(int Original, LivingEntityRenderState State) {
        return HidePlayersModule.INSTANCE.Tint(State, Original);
    }
}
