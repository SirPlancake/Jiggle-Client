package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.dungeons.misc.LeapMenuModule;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.module.misc.other.AuctionBazaarModule;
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
        boolean Leaping = LeapMenuModule.Handles(Self);
        boolean Finding = PartyFinderModule.Handles(Self);
        boolean Trading = AuctionBazaarModule.Handles(Self);
        if (!Leaping && !Finding && !Trading && !TerminalSolverModule.Handles(Self)) return;
        Minecraft Game = Minecraft.getInstance();
        int MouseX = (int) Game.mouseHandler.getScaledXPos(Game.getWindow());
        int MouseY = (int) Game.mouseHandler.getScaledYPos(Game.getWindow());
        if (Leaping) LeapMenuModule.Draw(Self, Graphics, MouseX, MouseY);
        else if (Finding) PartyFinderModule.Draw(Graphics, MouseX, MouseY);
        else if (Trading) AuctionBazaarModule.Draw(Graphics, MouseX, MouseY);
        else TerminalSolverModule.Draw(Self, Graphics, MouseX, MouseY);
        Info.cancel();
    }
}