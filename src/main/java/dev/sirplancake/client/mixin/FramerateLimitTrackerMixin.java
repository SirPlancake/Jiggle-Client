package dev.sirplancake.client.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FramerateLimitTracker.class)
public class FramerateLimitTrackerMixin {
    @Inject(method = "getThrottleReason", at = @At("RETURN"), cancellable = true)
    private void OnGetThrottleReason(CallbackInfoReturnable<FramerateLimitTracker.FramerateThrottleReason> Info) {
        if (Info.getReturnValue() == FramerateLimitTracker.FramerateThrottleReason.OUT_OF_LEVEL_MENU) Info.setReturnValue(FramerateLimitTracker.FramerateThrottleReason.NONE);
    }
}
