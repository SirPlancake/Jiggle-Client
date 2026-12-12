package dev.sirplancake.client.mixin;

import com.mojang.blaze3d.platform.IconSet;
import com.mojang.blaze3d.platform.Window;
import dev.sirplancake.client.util.WindowUtil;
import net.minecraft.server.packs.PackResources;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public class WindowMixin {
    @Shadow @Final private long handle;
    @Inject(method = "setIcon", at = @At("HEAD"), cancellable = true)
    private void OnSetIcon(PackResources Vanilla, IconSet Icons, CallbackInfo Info) {
        if (WindowUtil.INSTANCE.SetIcon(handle, Vanilla, Icons)) Info.cancel();
    }
}