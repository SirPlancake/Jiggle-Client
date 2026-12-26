package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.dungeons.misc.ChestProfitModule;
import dev.sirplancake.client.module.dungeons.misc.LeapMenuModule;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.module.misc.automation.AutoExperimentsModule;
import dev.sirplancake.client.module.misc.automation.MuseumCrafterModule;
import dev.sirplancake.client.module.misc.other.AuctionBazaarModule;
import dev.sirplancake.client.screen.ScreenCover;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class ContainerScreenMixin {
    @Inject(method = "extractContents", at = @At("TAIL"))
    private void OnContents(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        ChestProfitModule.Draw((AbstractContainerScreen<?>) (Object) this, Graphics);
    }

    @WrapOperation(method = "extractLabels", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V", ordinal = 0))
    private void OnTitle(GuiGraphicsExtractor Graphics, Font Letters, Component Title, int X, int Y, int Color, boolean Shadow, Operation<Void> Original) {
        Original.call(Graphics, Letters, ChestProfitModule.DrawTitle((AbstractContainerScreen<?>) (Object) this, Graphics, Title, X, Y, Color), X, Y, Color, Shadow);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void OnClick(MouseButtonEvent Event, boolean DoubleClick, CallbackInfoReturnable<Boolean> Info) {
        Screen Self = (Screen) (Object) this;
        if (LeapMenuModule.Handles(Self)) {
            LeapMenuModule.Click(Self, Event.x(), Event.y());
            Info.setReturnValue(true);
            return;
        }
        if (PartyFinderModule.Handles(Self)) {
            PartyFinderModule.Click(Self, Event.x(), Event.y(), Event.button());
            Info.setReturnValue(true);
            return;
        }
        if (AuctionBazaarModule.Handles(Self)) {
            AuctionBazaarModule.Click(Self, Event.x(), Event.y(), Event.button());
            Info.setReturnValue(true);
            return;
        }
        if (!TerminalSolverModule.Handles(Self)) return;
        TerminalSolverModule.Click(Self, Event.x(), Event.y(), Event.button());
        Info.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void OnKey(KeyEvent Event, CallbackInfoReturnable<Boolean> Info) {
        Screen Self = (Screen) (Object) this;
        if (LeapMenuModule.Handles(Self) && LeapMenuModule.Press(Self, Event.key())) Info.setReturnValue(true);
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void OnManualClose(CallbackInfo Info) {
        AutoExperimentsModule.OnManualClose();
        MuseumCrafterModule.OnManualClose();
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void OnDrag(CallbackInfoReturnable<Boolean> Info) {
        if (ScreenCover.Covers((Screen) (Object) this)) Info.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void OnRelease(CallbackInfoReturnable<Boolean> Info) {
        if (!ScreenCover.Covers((Screen) (Object) this)) return;
        PartyFinderModule.Release();
        AuctionBazaarModule.Release();
        Info.setReturnValue(true);
    }
}
