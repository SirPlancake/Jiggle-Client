package dev.sirplancake.client.mixin;

import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.WindowUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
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

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void OnShouldEntityAppearGlowing(Entity Target, CallbackInfoReturnable<Boolean> Info) {
        if (EntityHighlightUtil.INSTANCE.Glows(Target)) Info.setReturnValue(true);
    }
}