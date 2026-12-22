package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.Window;
import dev.sirplancake.client.util.WindowUtil;
import dev.sirplancake.client.version.WindowIcon;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public class WindowMixin {
    @Shadow @Final private long handle;
    @Inject(method = {"setIcon(Lnet/minecraft/server/packs/PackResources;Lcom/mojang/blaze3d/platform/IconSet;)V", "setIcon(Lnet/minecraft/server/packs/PackMetadataResources;Lcom/mojang/blaze3d/platform/IconSet;)V"}, at = @At("HEAD"), cancellable = true)
    private void OnSetIcon(CallbackInfo Info, @Local(argsOnly = true) IconSet Icons) {
        if (WindowUtil.INSTANCE.SetIcon(handle, WindowIcon.INSTANCE.Vanilla(), Icons)) Info.cancel();
    }
}