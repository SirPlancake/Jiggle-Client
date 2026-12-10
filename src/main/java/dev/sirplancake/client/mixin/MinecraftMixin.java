package dev.sirplancake.client.mixin;

import dev.sirplancake.client.util.WindowUtil;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "createTitle", at = @At("HEAD"), cancellable = true)
    private void OnCreateTitle(CallbackInfoReturnable<String> Info) {
        Info.setReturnValue(WindowUtil.INSTANCE.Title());
    }
}