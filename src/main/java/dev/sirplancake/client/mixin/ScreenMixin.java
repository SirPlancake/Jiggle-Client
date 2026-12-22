package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public class ScreenMixin {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    private void OnRender(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        Screen Self = (Screen) (Object) this;
        if (!TerminalSolverModule.Handles(Self)) return;
        Minecraft Game = Minecraft.getInstance();
        TerminalSolverModule.Draw(Self, Graphics, (int) Game.mouseHandler.getScaledXPos(Game.getWindow()), (int) Game.mouseHandler.getScaledYPos(Game.getWindow()));
        Info.cancel();
    }
}