package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public class LevelExtractorMixin {
    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void OnExtractStart(CallbackInfo Info) {
        HidePlayersModule.INSTANCE.EnterWorld();
    }

    @Inject(method = "extractVisibleEntities", at = @At("RETURN"))
    private void OnExtractEnd(CallbackInfo Info) {
        HidePlayersModule.INSTANCE.LeaveWorld();
    }
}
