package dev.sirplancake.client.mixin;

import dev.sirplancake.client.version.JiggleTitleScreen;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Component Title) {
        super(Title);
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void OnExtractRenderState(GuiGraphicsExtractor Graphics, int MouseX, int MouseY, float Delta, CallbackInfo Info) {
        if (!((Object) this instanceof JiggleTitleScreen)) return;
        super.extractRenderState(Graphics, MouseX, MouseY, Delta);
        Info.cancel();
    }
}