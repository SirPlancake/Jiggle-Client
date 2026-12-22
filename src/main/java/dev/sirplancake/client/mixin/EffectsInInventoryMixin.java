package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.misc.render.HideEffectsModule;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EffectsInInventory.class)
public class EffectsInInventoryMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void OnExtractRenderState(CallbackInfo Info) {
        if (HideEffectsModule.INSTANCE.getEnabled()) Info.cancel();
    }
}