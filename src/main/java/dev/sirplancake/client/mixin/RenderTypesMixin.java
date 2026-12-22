package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import dev.sirplancake.client.version.FadedTypes;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderTypes.class)
public class RenderTypesMixin {
    @Inject(method = {"armorCutoutNoCull", "armorCutoutNoCullGlint", "armorTrim"}, at = @At("HEAD"), cancellable = true)
    private static void OnArmorCutout(CallbackInfoReturnable<RenderType> Info, @Local(argsOnly = true) Identifier Texture) {
        if (HidePlayersModule.INSTANCE.getFading()) Info.setReturnValue(FadedTypes.INSTANCE.Armor(Texture));
    }

    @Inject(method = "entityCutout(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;", at = @At("HEAD"), cancellable = true)
    private static void OnEntityCutout(Identifier Texture, CallbackInfoReturnable<RenderType> Info) {
        if (HidePlayersModule.INSTANCE.getFading()) Info.setReturnValue(RenderTypes.entityTranslucent(Texture));
    }
}