package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import dev.sirplancake.client.util.EntityHighlightUtil;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.world.entity.Entity;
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

    // Mobs in chunk sections that were never in view, and so never built, are skipped even when they glow.
    @ModifyExpressionValue(method = "isEntityVisible", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;isOutsideBuildHeight(I)Z"))
    private boolean OnSectionCheck(boolean Outside, @Local(argsOnly = true) Entity Target) {
        return Outside || EntityHighlightUtil.INSTANCE.Glows(Target);
    }
}
