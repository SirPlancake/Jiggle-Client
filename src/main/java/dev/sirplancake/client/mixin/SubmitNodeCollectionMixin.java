package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.misc.render.HidePlayersModule;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(SubmitNodeCollection.class)
public class SubmitNodeCollectionMixin {
    @ModifyVariable(method = "submitModel", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private int OnModelColor(int Color) {
        return HidePlayersModule.INSTANCE.FadeModel(Color);
    }

    @ModifyVariable(method = "submitCustomGeometry", at = @At("HEAD"), argsOnly = true)
    private SubmitNodeCollector.CustomGeometryRenderer OnCustomGeometry(SubmitNodeCollector.CustomGeometryRenderer Renderer) {
        return HidePlayersModule.INSTANCE.FadeGeometry(Renderer);
    }
}