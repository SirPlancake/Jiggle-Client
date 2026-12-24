package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.sirplancake.client.screen.ScreenCover;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Gui.class, priority = 2000)
public class GuiScreenMixin {
    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void OnDraw(Screen Open, GuiGraphicsExtractor Graphics, int MouseX, int MouseY, float Delta, Operation<Void> Original) {
        if (ScreenCover.Covers(Open)) Open.extractRenderStateWithTooltipAndSubtitles(Graphics, MouseX, MouseY, Delta);
        else Original.call(Open, Graphics, MouseX, MouseY, Delta);
    }
}