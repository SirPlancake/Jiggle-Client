package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    private void OnRender(GuiGraphicsExtractor Graphics, int MouseX, int MouseY, float PartialTick, CallbackInfo Info) {
        Screen Self = (Screen) (Object) this;
        if (!TerminalSolverModule.Handles(Self)) return;
        TerminalSolverModule.Draw(Self, Graphics, MouseX, MouseY);
        Info.cancel();
    }
}
